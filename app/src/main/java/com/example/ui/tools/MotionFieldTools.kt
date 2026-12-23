package com.example.ui.tools

import android.hardware.Sensor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hardware.HapticController
import com.example.hardware.SensorFlowFactory
import com.example.ui.components.AxisLegendRow
import com.example.ui.components.InstrumentCard
import com.example.ui.components.LiveSparkline
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.MultiAxisChart
import com.example.ui.components.StatusPill
import com.example.ui.components.UnavailableSensorBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

@Composable
fun MagnetometerToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
    haptics: HapticController,
    hapticsEnabled: Boolean,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Magnetometer Unavailable",
                message = "Metal detection requires a magnetic field sensor.",
            )
        }
        return
    }

    val reading by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_MAGNETIC_FIELD, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val history = remember { mutableStateListOf<Float>() }
    var baselineUt by remember { mutableFloatStateOf(0f) }
    var peakUt by remember { mutableFloatStateOf(0f) }

    val x = reading?.values?.getOrElse(0) { 0f } ?: 0f
    val y = reading?.values?.getOrElse(1) { 0f } ?: 0f
    val z = reading?.values?.getOrElse(2) { 0f } ?: 0f
    val totalUt = sqrt(x * x + y * y + z * z)
    val deltaUt = abs(totalUt - baselineUt)
    val isAlert = (if (baselineUt > 0f) deltaUt else totalUt) > 95f

    LaunchedEffect(reading) {
        if (reading != null) {
            if (totalUt > peakUt) peakUt = totalUt
            history.add(totalUt)
            if (history.size > 60) history.removeAt(0)
            if (isAlert) haptics.tick(hapticsEnabled)
        }
    }

    val fieldColor = when {
        totalUt > 140f -> accents.coral
        totalUt > 75f -> accents.amber
        else -> accents.emerald
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusPill(
            label = if (isAlert) "MAGNETIC SPIKE DETECTED" else "NORMAL FIELD",
            color = fieldColor,
            pulsing = isAlert,
        )

        Text(
            text = String.format(Locale.US, "%.1f", totalUt),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 58.sp,
            color = fieldColor,
        )
        Text(
            text = if (baselineUt > 0f) {
                String.format(Locale.US, "µT  (Δ %.1f µT from zero)", deltaUt)
            } else {
                "µT  (Earth baseline ≈ 25–65 µT)"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LiveSparkline(values = history.toList(), color = fieldColor, minVal = 0f, height = 140.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox("X", String.format(Locale.US, "%.1f", x), "µT", accents.coral, Modifier.weight(1f))
            MetricReadoutBox("Y", String.format(Locale.US, "%.1f", y), "µT", accents.emerald, Modifier.weight(1f))
            MetricReadoutBox("Z", String.format(Locale.US, "%.1f", z), "µT", accents.cyan, Modifier.weight(1f))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { baselineUt = totalUt },
                colors = ButtonDefaults.buttonColors(containerColor = fieldColor),
                modifier = Modifier.weight(1f),
            ) {
                Text("Zero Baseline", color = Color(0xFF0A0A0A), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    baselineUt = 0f
                    peakUt = 0f
                    history.clear()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Reset")
            }
        }

        InstrumentCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Peak Captured", style = MaterialTheme.typography.titleSmall)
                Text(
                    String.format(Locale.US, "%.1f µT", peakUt),
                    style = MaterialTheme.typography.labelLarge,
                    color = accents.coral,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Zero the baseline away from metal, then slowly sweep near walls or cables to detect ferrous objects.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AccelerometerToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Accelerometer Unavailable",
                message = "This device lacks a hardware accelerometer.",
            )
        }
        return
    }

    val reading by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_ACCELEROMETER, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val xHist = remember { mutableStateListOf<Float>() }
    val yHist = remember { mutableStateListOf<Float>() }
    val zHist = remember { mutableStateListOf<Float>() }
    var peakG by remember { mutableFloatStateOf(0f) }

    val x = reading?.values?.getOrElse(0) { 0f } ?: 0f
    val y = reading?.values?.getOrElse(1) { 0f } ?: 0f
    val z = reading?.values?.getOrElse(2) { 0f } ?: 0f
    val mag = sqrt(x * x + y * y + z * z)
    val gForce = mag / 9.80665f

    LaunchedEffect(reading) {
        if (reading != null) {
            if (gForce > peakG) peakG = gForce
            xHist.add(x); yHist.add(y); zHist.add(z)
            if (xHist.size > 60) {
                xHist.removeAt(0); yHist.removeAt(0); zHist.removeAt(0)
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
        StatusPill(label = "PEAK ${String.format(Locale.US, "%.2f", peakG)} G", color = accents.cyan, pulsing = true)

        Text(
            text = String.format(Locale.US, "%.2f G", gForce),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 54.sp,
            color = accents.cyan,
        )
        Text(
            text = String.format(Locale.US, "Magnitude %.2f m/s²", mag),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        MultiAxisChart(
            xValues = xHist.toList(),
            yValues = yHist.toList(),
            zValues = zHist.toList(),
            rangeAbs = 20f,
            height = 175.dp,
        )
        AxisLegendRow("X (m/s²)", "Y (m/s²)", "Z (m/s²)")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox("X-Axis", String.format(Locale.US, "%+.2f", x), "m/s²", accents.coral, Modifier.weight(1f))
            MetricReadoutBox("Y-Axis", String.format(Locale.US, "%+.2f", y), "m/s²", accents.emerald, Modifier.weight(1f))
            MetricReadoutBox("Z-Axis", String.format(Locale.US, "%+.2f", z), "m/s²", accents.cyan, Modifier.weight(1f))
        }

        OutlinedButton(
            onClick = {
                peakG = 0f
                xHist.clear(); yHist.clear(); zHist.clear()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reset Peak & Trace")
        }
    }
}

@Composable
fun GyroscopeToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Gyroscope Unavailable",
                message = "This device does not include a hardware gyroscope.",
            )
        }
        return
    }

    val reading by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_GYROSCOPE, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val xHist = remember { mutableStateListOf<Float>() }
    val yHist = remember { mutableStateListOf<Float>() }
    val zHist = remember { mutableStateListOf<Float>() }
    var peakRad by remember { mutableFloatStateOf(0f) }

    val x = reading?.values?.getOrElse(0) { 0f } ?: 0f
    val y = reading?.values?.getOrElse(1) { 0f } ?: 0f
    val z = reading?.values?.getOrElse(2) { 0f } ?: 0f
    val totalRad = sqrt(x * x + y * y + z * z)

    LaunchedEffect(reading) {
        if (reading != null) {
            if (totalRad > peakRad) peakRad = totalRad
            xHist.add(x); yHist.add(y); zHist.add(z)
            if (xHist.size > 60) {
                xHist.removeAt(0); yHist.removeAt(0); zHist.removeAt(0)
            }
        }
    }

    val indigo = accents.indigo
    val cyan = accents.cyan
    val coral = accents.coral

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusPill(label = "PEAK ${String.format(Locale.US, "%.2f", peakRad)} RAD/S", color = indigo, pulsing = true)

        // Rotating Gimbal Ring Visual
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 14f
                rotate(degrees = (z * 32f).coerceIn(-180f, 180f), pivot = c) {
                    drawCircle(color = indigo.copy(alpha = 0.2f), radius = r, center = c, style = Stroke(4f))
                    drawArc(
                        color = indigo,
                        startAngle = -35f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(width = 7f, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = cyan,
                        startAngle = 145f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2, r * 2),
                        style = Stroke(width = 7f, cap = StrokeCap.Round),
                    )
                }
                val innerX = (y * 12f).coerceIn(-r * 0.6f, r * 0.6f)
                val innerY = (x * 12f).coerceIn(-r * 0.6f, r * 0.6f)
                drawOval(
                    color = coral.copy(alpha = 0.65f),
                    topLeft = Offset(c.x - r * 0.55f + innerX * 0.2f, c.y - r * 0.35f + innerY * 0.2f),
                    size = Size(r * 1.1f, r * 0.7f),
                    style = Stroke(3f),
                )
                drawCircle(color = cyan, radius = 9f, center = Offset(c.x + innerX, c.y + innerY))
            }
        }

        MultiAxisChart(xHist.toList(), yHist.toList(), zHist.toList(), rangeAbs = 6f, height = 140.dp)
        AxisLegendRow("Roll X", "Pitch Y", "Yaw Z")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox("X", String.format(Locale.US, "%+.2f", x), "rad/s", accents.coral, Modifier.weight(1f))
            MetricReadoutBox("Y", String.format(Locale.US, "%+.2f", y), "rad/s", accents.emerald, Modifier.weight(1f))
            MetricReadoutBox("Z", String.format(Locale.US, "%+.2f", z), "rad/s", accents.cyan, Modifier.weight(1f))
        }

        OutlinedButton(
            onClick = {
                peakRad = 0f
                xHist.clear(); yHist.clear(); zHist.clear()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Reset Peak")
        }
    }
}

@Composable
fun SeismometerToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Motion Sensor Unavailable",
                message = "Seismometer requires a linear acceleration or accelerometer sensor.",
            )
        }
        return
    }

    val sensorType = remember(context) {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as android.hardware.SensorManager
        if (sm.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null) {
            Sensor.TYPE_LINEAR_ACCELERATION
        } else {
            Sensor.TYPE_ACCELEROMETER
        }
    }

    val reading by remember(context, sensorType, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, sensorType, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val trace = remember { mutableStateListOf<Float>() }
    var peakShock by remember { mutableFloatStateOf(0f) }
    var sensitivity by remember { mutableFloatStateOf(2f) }

    val rawTremor = reading?.let { r ->
        val mag = sqrt(r.values[0] * r.values[0] + r.values[1] * r.values[1] + r.values[2] * r.values[2])
        if (sensorType == Sensor.TYPE_LINEAR_ACCELERATION) mag else abs(mag - 9.80665f)
    } ?: 0f

    LaunchedEffect(reading) {
        if (reading != null) {
            if (rawTremor > peakShock) peakShock = rawTremor
            trace.add(rawTremor)
            if (trace.size > 90) trace.removeAt(0)
        }
    }

    val statusText = when {
        rawTremor < 0.15f -> "STILL"
        rawTremor < 0.6f -> "MICRO-VIBRATION"
        rawTremor < 2.0f -> "MODERATE TREMOR"
        else -> "STRONG SHOCK"
    }
    val statusColor = when {
        rawTremor < 0.15f -> accents.emerald
        rawTremor < 0.6f -> accents.cyan
        rawTremor < 2.0f -> accents.amber
        else -> accents.coral
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusPill(label = statusText, color = statusColor, pulsing = rawTremor >= 0.15f)

        Text(
            text = String.format(Locale.US, "%.2f", rawTremor),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 54.sp,
            color = statusColor,
        )
        Text("m/s² vibration amplitude", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LiveSparkline(
            values = trace.toList(),
            color = statusColor,
            minVal = 0f,
            maxVal = (5f / sensitivity).coerceAtLeast(0.5f),
            height = 175.dp,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricReadoutBox(
                label = "Peak Shock",
                value = String.format(Locale.US, "%.2f", peakShock),
                unit = "m/s²",
                accent = accents.coral,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Source",
                value = if (sensorType == Sensor.TYPE_LINEAR_ACCELERATION) "Linear" else "Accel HP",
                accent = accents.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        InstrumentCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Gain / Sensitivity", style = MaterialTheme.typography.titleSmall)
                Text(String.format(Locale.US, "%.1fx", sensitivity), style = MaterialTheme.typography.labelLarge, color = accents.cyan)
            }
            Slider(
                value = sensitivity,
                onValueChange = { sensitivity = it },
                valueRange = 0.5f..8f,
                colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan),
            )
        }

        OutlinedButton(
            onClick = {
                peakShock = 0f
                trace.clear()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Clear Seismograph")
        }
    }
}
