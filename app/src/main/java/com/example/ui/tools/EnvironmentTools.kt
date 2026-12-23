package com.example.ui.tools

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.UnitSystem
import com.example.hardware.GpsLocationFlow
import com.example.hardware.HapticController
import com.example.hardware.SensorFlowFactory
import com.example.ui.components.InstrumentCard
import com.example.ui.components.LiveSparkline
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.PermissionRequiredCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UnavailableSensorBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import java.util.Locale

@Composable
fun BarometerToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
    unitSystem: UnitSystem,
    seaLevelHpa: Float,
    onSaveSeaLevel: (Float) -> Unit,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Barometer Sensor Unavailable",
                message = "Your device does not include a hardware atmospheric pressure sensor.",
            )
        }
        return
    }

    val reading by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_PRESSURE, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    val history = remember { mutableStateListOf<Float>() }
    val pressureHpa = reading?.values?.getOrElse(0) { seaLevelHpa } ?: seaLevelHpa

    LaunchedEffect(reading) {
        if (reading != null) {
            history.add(pressureHpa)
            if (history.size > 60) history.removeAt(0)
        }
    }

    val altitudeM = SensorManager.getAltitude(seaLevelHpa, pressureHpa)
    val inHg = pressureHpa * 0.029529983f
    val psi = pressureHpa * 0.01450377f

    val weatherHint = when {
        pressureHpa < 995f -> "Low Pressure / Stormy"
        pressureHpa < 1010f -> "Unsettled / Cloudy"
        pressureHpa < 1022f -> "Fair / Normal"
        else -> "High Pressure / Clear"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StatusPill(label = weatherHint.uppercase(), color = accents.cyan, pulsing = reading != null)

        val primaryVal = if (unitSystem == UnitSystem.METRIC) pressureHpa else inHg
        val primaryUnit = if (unitSystem == UnitSystem.METRIC) "hPa / mbar" else "inHg"

        Text(
            text = String.format(Locale.US, if (unitSystem == UnitSystem.METRIC) "%.1f" else "%.2f", primaryVal),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 54.sp,
            color = accents.cyan,
        )
        Text(primaryUnit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LiveSparkline(values = history.toList(), color = accents.cyan, height = 130.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val altText = if (unitSystem == UnitSystem.METRIC) {
                String.format(Locale.US, "%.0f", altitudeM) to "m"
            } else {
                String.format(Locale.US, "%.0f", altitudeM * 3.28084f) to "ft"
            }
            MetricReadoutBox("Altitude", altText.first, altText.second, accents.emerald, Modifier.weight(1f))
            MetricReadoutBox("inHg", String.format(Locale.US, "%.2f", inHg), "", accents.amber, Modifier.weight(1f))
            MetricReadoutBox("PSI", String.format(Locale.US, "%.2f", psi), "", accents.indigo, Modifier.weight(1f))
        }

        InstrumentCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Sea-Level Reference (QNH)", style = MaterialTheme.typography.titleSmall)
                Text(
                    String.format(Locale.US, "%.1f hPa", seaLevelHpa),
                    style = MaterialTheme.typography.labelLarge,
                    color = accents.cyan,
                )
            }
            Slider(
                value = seaLevelHpa,
                onValueChange = onSaveSeaLevel,
                valueRange = 970f..1050f,
                colors = SliderDefaults.colors(thumbColor = accents.cyan, activeTrackColor = accents.cyan),
            )
            OutlinedButton(
                onClick = { onSaveSeaLevel(1013.25f) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Reset Standard (1013.25 hPa)")
            }
        }
    }
}

@Composable
fun GpsSpeedToolContent(
    isAvailable: Boolean,
    unitSystem: UnitSystem,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "GPS Unavailable",
                message = "No GNSS/GPS receiver hardware was detected on this device.",
            )
        }
        return
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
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
                title = "Location Access Needed",
                description = "Enable precise location to read live GNSS speed, coordinates, altitude, and bearing. Data stays on your device.",
                buttonLabel = "Enable GPS",
                accent = accents.emerald,
                icon = Icons.Rounded.LocationOn,
                onRequest = {
                    launcher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        )
                    )
                },
            )
            return@Column
        }

        val gps by remember(context, hasPermission) {
            GpsLocationFlow.observeLocation(context)
        }.collectAsStateWithLifecycle(initialValue = null)

        var maxSpeedMps by remember { mutableFloatStateOf(0f) }
        val speedMps = gps?.speedMps ?: 0f
        LaunchedEffect(gps) {
            if (speedMps > maxSpeedMps) maxSpeedMps = speedMps
        }

        val isMetric = unitSystem == UnitSystem.METRIC
        val speedFactor = if (isMetric) 3.6f else 2.23694f
        val speedUnit = if (isMetric) "km/h" else "mph"
        val displaySpeed = speedMps * speedFactor

        StatusPill(
            label = if (gps != null) "FIX · ${gps!!.provider.uppercase()}" else "ACQUIRING SATELLITES…",
            color = if (gps != null) accents.emerald else accents.amber,
            pulsing = gps != null,
        )

        Text(
            text = String.format(Locale.US, "%.1f", displaySpeed),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 64.sp,
            color = accents.emerald,
        )
        Text(speedUnit, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricReadoutBox(
                label = "Max Speed",
                value = String.format(Locale.US, "%.1f", maxSpeedMps * speedFactor),
                unit = speedUnit,
                accent = accents.amber,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Accuracy",
                value = gps?.let { String.format(Locale.US, "±%.0f", it.accuracyM) } ?: "--",
                unit = "m",
                accent = accents.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val altText = gps?.let {
                if (isMetric) String.format(Locale.US, "%.0f", it.altitudeM) to "m"
                else String.format(Locale.US, "%.0f", it.altitudeM * 3.28084) to "ft"
            } ?: ("--" to "")
            MetricReadoutBox("Altitude", altText.first, altText.second, accents.indigo, Modifier.weight(1f))
            MetricReadoutBox(
                "Heading",
                gps?.let { if (it.hasBearing) "${it.bearingDeg.toInt()}°" else "--" } ?: "--",
                "",
                accents.cyan,
                Modifier.weight(1f),
            )
        }

        InstrumentCard {
            Text("Coordinates", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            val latText = gps?.let { String.format(Locale.US, "%.6f", it.latitude) } ?: "Waiting for fix…"
            val lonText = gps?.let { String.format(Locale.US, "%.6f", it.longitude) } ?: "Waiting for fix…"
            Text("LAT  $latText", fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp, color = accents.emerald)
            Text("LON  $lonText", fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp, color = accents.cyan)
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = {
                    gps?.let {
                        val text = "${String.format(Locale.US, "%.6f", it.latitude)}, ${String.format(Locale.US, "%.6f", it.longitude)}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("GPS Coordinates", text))
                        Toast.makeText(context, "Coordinates copied", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = gps != null,
                colors = ButtonDefaults.buttonColors(containerColor = accents.emerald),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = Color(0xFF042017))
                Spacer(modifier = Modifier.size(8.dp))
                Text("Copy Coordinates", color = Color(0xFF042017), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ProximityStepsToolContent(
    sensorDelayUs: Int,
    haptics: HapticController,
    hapticsEnabled: Boolean,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents
    val sm = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hasProx = remember(sm) { sm.getDefaultSensor(Sensor.TYPE_PROXIMITY) != null }
    val hasStep = remember(sm) { sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null }
    val proxMaxRange = remember(sm) { sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.maximumRange ?: 5f }

    var hasActivityPerm by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
                    PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    val activityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasActivityPerm = granted }

    val proxReading by remember(context, hasProx, sensorDelayUs) {
        if (hasProx) SensorFlowFactory.observeSensor(context, Sensor.TYPE_PROXIMITY, sensorDelayUs)
        else kotlinx.coroutines.flow.emptyFlow()
    }.collectAsStateWithLifecycle(initialValue = null)

    val stepReading by remember(context, hasStep, hasActivityPerm) {
        if (hasStep && hasActivityPerm) {
            SensorFlowFactory.observeSensor(context, Sensor.TYPE_STEP_COUNTER, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            kotlinx.coroutines.flow.emptyFlow()
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    var waveCount by remember { mutableIntStateOf(0) }
    var wasNear by remember { mutableStateOf(false) }
    val distCm = proxReading?.values?.getOrElse(0) { proxMaxRange } ?: proxMaxRange
    val isNear = proxReading != null && distCm < proxMaxRange * 0.9f

    LaunchedEffect(isNear) {
        if (isNear && !wasNear) {
            waveCount += 1
            haptics.tick(hapticsEnabled)
        }
        wasNear = isNear
    }

    var baselineSteps by remember { mutableFloatStateOf(-1f) }
    val rawSteps = stepReading?.values?.getOrElse(0) { 0f } ?: 0f
    LaunchedEffect(stepReading) {
        if (stepReading != null && baselineSteps < 0f) {
            baselineSteps = rawSteps
        }
    }
    val sessionSteps = if (baselineSteps >= 0f) (rawSteps - baselineSteps).toInt().coerceAtLeast(0) else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Proximity Section
        if (hasProx) {
            InstrumentCard(
                borderColor = if (isNear) accents.coral else accents.border,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Proximity Sensor", style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        label = if (isNear) "NEAR" else "FAR",
                        color = if (isNear) accents.coral else accents.emerald,
                        pulsing = isNear,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background((if (isNear) accents.coral else accents.emerald).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = if (isNear) accents.coral else accents.emerald,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricReadoutBox("Distance", String.format(Locale.US, "%.1f", distCm), "cm", accents.cyan, Modifier.weight(1f))
                    MetricReadoutBox("Wave Count", "$waveCount", "triggers", accents.amber, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { waveCount = 0 },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Reset Wave Counter")
                }
            }
        } else {
            UnavailableSensorBanner(
                title = "Proximity Sensor Unavailable",
                message = "No proximity hardware sensor found on this device.",
            )
        }

        // Step Counter Section
        if (hasStep) {
            if (!hasActivityPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                PermissionRequiredCard(
                    title = "Activity Recognition Needed",
                    description = "Grant Activity Recognition permission to read the low-power hardware step counter.",
                    buttonLabel = "Enable Step Counter",
                    accent = accents.emerald,
                    icon = Icons.Rounded.DirectionsWalk,
                    onRequest = { activityLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) },
                )
            } else {
                InstrumentCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hardware Pedometer", style = MaterialTheme.typography.titleMedium)
                        StatusPill(label = "LOW-POWER", color = accents.emerald, pulsing = stepReading != null)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "$sessionSteps",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        color = accents.emerald,
                    )
                    Text(
                        "steps this session (total since boot: ${rawSteps.toInt()})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { baselineSteps = rawSteps },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Zero Session Steps")
                    }
                }
            }
        } else {
            UnavailableSensorBanner(
                title = "Step Counter Unavailable",
                message = "This device does not expose a hardware step counter sensor.",
            )
        }
    }
}
