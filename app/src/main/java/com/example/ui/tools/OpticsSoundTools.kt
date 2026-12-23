package com.example.ui.tools

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UnitSystem
import com.example.hardware.HapticController
import com.example.hardware.SensorFlowFactory
import com.example.hardware.SoundMeterEngine
import com.example.hardware.ToneGeneratorEngine
import com.example.hardware.TorchController
import com.example.hardware.Waveform
import com.example.ui.components.InstrumentCard
import com.example.ui.components.LiveSparkline
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.PermissionRequiredCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UnavailableSensorBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import kotlinx.coroutines.delay
import java.util.Locale

private enum class TorchMode(val label: String) {
    STEADY("Steady"),
    STROBE("Strobe"),
    SOS("SOS"),
}

@Composable
fun FlashlightToolContent(
    torch: TorchController,
    haptics: HapticController,
    hapticsEnabled: Boolean,
) {
    val accents = SensorKitTheme.accents
    var isOn by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(TorchMode.STEADY) }
    var strobeHz by remember { mutableFloatStateOf(4f) }
    var strength by remember { mutableIntStateOf(torch.maxStrengthLevel) }
    var screenLightColor by remember { mutableStateOf<Color?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            torch.setTorch(false)
        }
    }

    LaunchedEffect(isOn, mode, strobeHz, strength) {
        if (!torch.isAvailable) return@LaunchedEffect
        if (!isOn) {
            torch.setTorch(false)
            return@LaunchedEffect
        }
        when (mode) {
            TorchMode.STEADY -> torch.setTorch(true, strength)
            TorchMode.STROBE -> {
                val halfPeriodMs = (500f / strobeHz.coerceIn(1f, 15f)).toLong()
                while (true) {
                    torch.setTorch(true, strength)
                    delay(halfPeriodMs)
                    torch.setTorch(false)
                    delay(halfPeriodMs)
                }
            }
            TorchMode.SOS -> {
                // Morse ... --- ...
                val unit = 180L
                val pattern = listOf(1, 1, 1, 3, 3, 3, 1, 1, 1)
                while (true) {
                    pattern.forEachIndexed { idx, units ->
                        torch.setTorch(true, strength)
                        delay(units * unit)
                        torch.setTorch(false)
                        delay(if (idx == 2 || idx == 5) unit * 3 else unit)
                    }
                    delay(unit * 6)
                }
            }
        }
    }

    if (screenLightColor != null) {
        Dialog(
            onDismissRequest = { screenLightColor = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(screenLightColor!!)
                    .clickable { screenLightColor = null },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.padding(bottom = 36.dp),
                ) {
                    Text(
                        "Tap anywhere to exit screen light",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (!torch.isAvailable) {
            UnavailableSensorBanner(
                title = "No LED Flash Detected",
                message = "Use the full-brightness Screen Light panels below as a soft portable lamp.",
            )
        }

        // Big Power Toggle Button
        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            onClick = {
                haptics.strongClick(hapticsEnabled)
                isOn = !isOn
            },
            enabled = torch.isAvailable,
            shape = CircleShape,
            color = if (isOn) accents.amber.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isOn) 3.dp else 1.5.dp,
                color = if (isOn) accents.amber else accents.border,
            ),
            modifier = Modifier
                .size(164.dp)
                .testTag("torch_power_button"),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = if (isOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = if (isOn) "Turn torch off" else "Turn torch on",
                    tint = if (isOn) accents.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isOn) "ACTIVE" else "TAP ON",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isOn) accents.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Mode chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TorchMode.entries.forEach { m ->
                val selected = mode == m
                FilterChip(
                    selected = selected,
                    onClick = { mode = m },
                    label = { Text(m.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accents.amber.copy(alpha = 0.18f),
                        selectedLabelColor = accents.amber,
                    ),
                )
            }
        }

        if (mode == TorchMode.STROBE) {
            InstrumentCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Strobe Frequency", style = MaterialTheme.typography.titleSmall)
                    Text(
                        String.format(Locale.US, "%.1f Hz", strobeHz),
                        style = MaterialTheme.typography.labelLarge,
                        color = accents.amber,
                    )
                }
                Slider(
                    value = strobeHz,
                    onValueChange = { strobeHz = it },
                    valueRange = 1f..12f,
                    colors = SliderDefaults.colors(thumbColor = accents.amber, activeTrackColor = accents.amber),
                )
            }
        }

        if (torch.maxStrengthLevel > 1) {
            InstrumentCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("LED Intensity", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "$strength / ${torch.maxStrengthLevel}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accents.amber,
                    )
                }
                Slider(
                    value = strength.toFloat(),
                    onValueChange = { strength = it.toInt().coerceIn(1, torch.maxStrengthLevel) },
                    valueRange = 1f..torch.maxStrengthLevel.toFloat(),
                    colors = SliderDefaults.colors(thumbColor = accents.amber, activeTrackColor = accents.amber),
                )
            }
        }

        // Screen Light Panels
        InstrumentCard {
            Text("Screen Light Panel", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Tap a preset to flood the display with uniform light.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ScreenSwatch("White", Color.White, Color.Black, Modifier.weight(1f)) {
                    screenLightColor = Color.White
                }
                ScreenSwatch("Warm", Color(0xFFFFD699), Color(0xFF2B1B00), Modifier.weight(1f)) {
                    screenLightColor = Color(0xFFFFD699)
                }
                ScreenSwatch("Red NV", Color(0xFFDC2626), Color.White, Modifier.weight(1f)) {
                    screenLightColor = Color(0xFFDC2626)
                }
            }
        }
    }
}

@Composable
private fun ScreenSwatch(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.15f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = fg, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SoundMeterToolContent(
    isAvailable: Boolean,
    calibrationDb: Float,
    onSaveCalibration: (Float) -> Unit,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Microphone Unavailable",
                message = "Sound Meter requires a microphone to measure acoustic pressure levels.",
            )
        }
        return
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(hasPermission) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        isRecording = granted
    }

    val history = remember { mutableStateListOf<Float>() }
    var currentDb by remember { mutableFloatStateOf(0f) }
    var minDb by remember { mutableFloatStateOf(999f) }
    var maxDb by remember { mutableFloatStateOf(0f) }
    var avgSum by remember { mutableFloatStateOf(0f) }
    var sampleCount by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(hasPermission, isRecording, calibrationDb) {
        if (hasPermission && isRecording) {
            errorMsg = null
            SoundMeterEngine.observeDecibels(calibrationDb).collect { reading ->
                if (reading.isError) {
                    errorMsg = reading.errorMessage
                    isRecording = false
                } else {
                    currentDb = reading.dbSplApprox
                    if (currentDb < minDb) minDb = currentDb
                    if (currentDb > maxDb) maxDb = currentDb
                    avgSum += currentDb
                    sampleCount += 1
                    history.add(currentDb)
                    if (history.size > 60) history.removeAt(0)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!hasPermission) {
            PermissionRequiredCard(
                title = "Microphone Access Needed",
                description = "Audio is processed strictly on-device in real time to calculate decibel levels. Nothing is recorded or saved.",
                buttonLabel = "Allow Microphone",
                accent = accents.coral,
                icon = Icons.Rounded.Mic,
                onRequest = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
            )
            return@Column
        }

        val levelLabel = when {
            currentDb < 35f -> "Whisper / Library"
            currentDb < 55f -> "Quiet Room"
            currentDb < 70f -> "Conversation"
            currentDb < 85f -> "City Traffic"
            else -> "Loud / Hearing Caution"
        }
        val levelColor = when {
            currentDb < 55f -> accents.emerald
            currentDb < 75f -> accents.cyan
            currentDb < 85f -> accents.amber
            else -> accents.coral
        }

        StatusPill(label = levelLabel.uppercase(), color = levelColor, pulsing = isRecording)

        Text(
            text = String.format(Locale.US, "%.1f", currentDb),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 62.sp,
            color = levelColor,
        )
        Text("dB SPL (approx.)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        if (errorMsg != null) {
            UnavailableSensorBanner(title = "Audio Error", message = errorMsg!!)
        }

        LiveSparkline(
            values = history.toList(),
            color = levelColor,
            minVal = 20f,
            maxVal = 110f,
            height = 135.dp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox(
                label = "Min",
                value = if (minDb < 900f) String.format(Locale.US, "%.1f", minDb) else "--",
                unit = "dB",
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Avg",
                value = if (sampleCount > 0) String.format(Locale.US, "%.1f", avgSum / sampleCount) else "--",
                unit = "dB",
                accent = accents.cyan,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Peak",
                value = if (maxDb > 0f) String.format(Locale.US, "%.1f", maxDb) else "--",
                unit = "dB",
                accent = accents.coral,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { isRecording = !isRecording },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecording) accents.coral else accents.emerald,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text(if (isRecording) "Pause" else "Start", color = Color(0xFF0A0A0A), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    minDb = 999f
                    maxDb = 0f
                    avgSum = 0f
                    sampleCount = 0
                    history.clear()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Reset Stats")
            }
        }

        InstrumentCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mic Calibration Offset", style = MaterialTheme.typography.titleSmall)
                Text(
                    String.format(Locale.US, "%+.0f dB", calibrationDb),
                    style = MaterialTheme.typography.labelLarge,
                    color = accents.cyan,
                )
            }
            Slider(
                value = calibrationDb,
                onValueChange = onSaveCalibration,
                valueRange = -20f..20f,
                colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan),
            )
        }
    }
}

@Composable
fun LightMeterToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
    unitSystem: UnitSystem,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Light Sensor Unavailable",
                message = "This device does not include an ambient light sensor.",
            )
        }
        return
    }

    val reading by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_LIGHT, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val history = remember { mutableStateListOf<Float>() }
    var minLux by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var maxLux by remember { mutableFloatStateOf(0f) }

    val lux = reading?.values?.getOrElse(0) { 0f } ?: 0f
    LaunchedEffect(reading) {
        if (reading != null) {
            if (lux < minLux) minLux = lux
            if (lux > maxLux) maxLux = lux
            history.add(lux)
            if (history.size > 60) history.removeAt(0)
        }
    }

    val footCandles = lux * 0.092903f
    val zoneLabel = when {
        lux < 10f -> "Dark / Night"
        lux < 100f -> "Dim Indoor"
        lux < 300f -> "Living Space"
        lux < 750f -> "Office / Desk"
        lux < 5000f -> "Bright Overcast"
        else -> "Direct Sunlight"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusPill(label = zoneLabel.uppercase(), color = accents.amber, pulsing = reading != null)

        val displayVal = if (unitSystem == UnitSystem.METRIC) lux else footCandles
        val displayUnit = if (unitSystem == UnitSystem.METRIC) "lux" else "fc"
        Text(
            text = String.format(Locale.US, "%.0f", displayVal),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 62.sp,
            color = accents.amber,
        )
        Text(displayUnit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LiveSparkline(values = history.toList(), color = accents.amber, height = 140.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox(
                label = "Min",
                value = if (minLux < Float.MAX_VALUE) String.format(Locale.US, "%.0f", minLux) else "--",
                unit = "lx",
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Max",
                value = String.format(Locale.US, "%.0f", maxLux),
                unit = "lx",
                accent = accents.amber,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Foot-cd",
                value = String.format(Locale.US, "%.1f", footCandles),
                unit = "fc",
                accent = accents.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedButton(
            onClick = {
                minLux = Float.MAX_VALUE
                maxLux = 0f
                history.clear()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reset Peak & Chart")
        }
    }
}

@Composable
fun ToneGeneratorToolContent() {
    val accents = SensorKitTheme.accents
    val engine = remember { ToneGeneratorEngine() }
    var isPlaying by remember { mutableStateOf(false) }
    var freqHz by remember { mutableFloatStateOf(440f) }
    var volume by remember { mutableFloatStateOf(0.5f) }
    var waveform by remember { mutableStateOf(Waveform.SINE) }

    DisposableEffect(Unit) {
        onDispose { engine.stop() }
    }

    LaunchedEffect(freqHz, volume, waveform, isPlaying) {
        if (isPlaying) {
            engine.updateParameters(freqHz.toDouble(), volume.toDouble(), waveform)
        }
    }

    val presets = listOf(100f to "Sub", 256f to "C4", 440f to "A4", 1000f to "1 kHz", 2000f to "2 kHz", 8000f to "8 kHz")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusPill(
            label = if (isPlaying) "${waveform.label.uppercase()} OUTPUT ACTIVE" else "STANDBY",
            color = if (isPlaying) accents.indigo else accents.textMuted,
            pulsing = isPlaying,
        )

        Text(
            text = "${freqHz.toInt()} Hz",
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 52.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )

        // Wave selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Waveform.entries.forEach { w ->
                val selected = waveform == w
                FilterChip(
                    selected = selected,
                    onClick = { waveform = w },
                    label = { Text(w.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accents.indigo.copy(alpha = 0.2f),
                        selectedLabelColor = accents.indigo,
                    ),
                )
            }
        }

        InstrumentCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Frequency", style = MaterialTheme.typography.titleSmall)
                Text("${freqHz.toInt()} Hz", style = MaterialTheme.typography.labelLarge, color = accents.indigo)
            }
            Slider(
                value = freqHz,
                onValueChange = { freqHz = it },
                valueRange = 40f..12000f,
                colors = SliderDefaults.colors(thumbColor = accents.indigo, activeTrackColor = accents.indigo),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Amplitude", style = MaterialTheme.typography.titleSmall)
                Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = accents.cyan)
            }
            Slider(
                value = volume,
                onValueChange = { volume = it },
                valueRange = 0.05f..1f,
                colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan),
            )
        }

        // Quick Presets
        InstrumentCard {
            Text("Frequency Presets", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { (hz, label) ->
                            OutlinedButton(
                                onClick = { freqHz = hz },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                if (isPlaying) {
                    engine.stop()
                    isPlaying = false
                } else {
                    engine.start(freqHz.toDouble(), volume.toDouble(), waveform)
                    isPlaying = true
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isPlaying) accents.coral else accents.indigo,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("tone_play_button"),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                if (isPlaying) "Stop Tone" else "Generate Tone",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
