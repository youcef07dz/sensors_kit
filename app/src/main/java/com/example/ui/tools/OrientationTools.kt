package com.example.ui.tools

import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hardware.HapticController
import com.example.hardware.OrientationReading
import com.example.hardware.SensorFlowFactory
import com.example.ui.components.InstrumentCard
import com.example.ui.components.MetricReadoutBox
import com.example.ui.components.StatusPill
import com.example.ui.components.UnavailableSensorBanner
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SensorKitTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun CompassToolContent(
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
                title = "Compass Sensor Unavailable",
                message = "This device does not report a rotation vector or magnetometer sensor required for heading.",
            )
        }
        return
    }

    val orientation by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeOrientation(context, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = OrientationReading())

    var lockedBearing by remember { mutableStateOf<Float?>(null) }
    val heading = ((orientation.azimuthDeg % 360f) + 360f) % 360f
    val cardinal = SensorFlowFactory.cardinalDirection(heading)

    val accuracyLabel = when (orientation.accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "HIGH"
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "MEDIUM"
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "LOW"
        else -> "CAL NEEDED"
    }
    val accuracyColor = when (orientation.accuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> accents.emerald
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> accents.cyan
        else -> accents.amber
    }

    val bearingDelta = lockedBearing?.let { target ->
        ((target - heading + 540f) % 360f) - 180f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusPill(label = orientation.source.uppercase(), color = accents.cyan, pulsing = true)
            StatusPill(label = "ACC: $accuracyLabel", color = accuracyColor)
        }

        // Large Heading Readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${heading.toInt()}°",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "$cardinal ${if (bearingDelta != null) "· TARGET ${if (bearingDelta >= 0) "+" else ""}${bearingDelta.toInt()}°" else ""}",
                style = MaterialTheme.typography.titleMedium,
                color = accents.cyan,
            )
        }

        // Precision Compass Rose Canvas
        val ringColor = accents.border
        val cyan = accents.cyan
        val coral = accents.coral
        val amber = accents.amber
        val textMuted = accents.textMuted

        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 10f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(color = ringColor.copy(alpha = 0.25f), radius = radius, center = center)
                drawCircle(color = ringColor, radius = radius, center = center, style = Stroke(width = 3f))
                drawCircle(color = ringColor.copy(alpha = 0.5f), radius = radius * 0.72f, center = center, style = Stroke(width = 1.5f))

                // Rotate dial opposite to heading so North stays accurate
                rotate(degrees = -heading, pivot = center) {
                    for (deg in 0 until 360 step 5) {
                        val isCardinal = deg % 90 == 0
                        val isMajor = deg % 30 == 0
                        val tickLen = when {
                            isCardinal -> 28f
                            isMajor -> 18f
                            else -> 9f
                        }
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val startR = radius - 6f
                        val endR = startR - tickLen
                        val tickColor = when {
                            deg == 0 -> coral
                            isCardinal -> cyan
                            isMajor -> textMuted.copy(alpha = 0.9f)
                            else -> textMuted.copy(alpha = 0.4f)
                        }
                        drawLine(
                            color = tickColor,
                            start = Offset(center.x + cos(rad).toFloat() * startR, center.y + sin(rad).toFloat() * startR),
                            end = Offset(center.x + cos(rad).toFloat() * endR, center.y + sin(rad).toFloat() * endR),
                            strokeWidth = if (isCardinal) 5f else if (isMajor) 3f else 1.5f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // North needle pointer
                    val northPath = Path().apply {
                        moveTo(center.x, center.y - radius * 0.60f)
                        lineTo(center.x - 16f, center.y)
                        lineTo(center.x + 16f, center.y)
                        close()
                    }
                    drawPath(northPath, color = coral)

                    val southPath = Path().apply {
                        moveTo(center.x, center.y + radius * 0.60f)
                        lineTo(center.x - 14f, center.y)
                        lineTo(center.x + 14f, center.y)
                        close()
                    }
                    drawPath(southPath, color = cyan.copy(alpha = 0.45f))

                    // Locked bearing marker
                    lockedBearing?.let { target ->
                        val rad = Math.toRadians((target - 90f).toDouble())
                        val markerPos = Offset(
                            center.x + cos(rad).toFloat() * (radius - 22f),
                            center.y + sin(rad).toFloat() * (radius - 22f),
                        )
                        drawCircle(color = amber, radius = 10f, center = markerPos)
                    }
                }

                // Fixed lubber line at top (phone forward)
                drawLine(
                    color = amber,
                    start = Offset(center.x, center.y - radius - 8f),
                    end = Offset(center.x, center.y - radius + 24f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )

                drawCircle(color = cyan, radius = 12f, center = center)
                drawCircle(color = Color(0xFF0B0F14), radius = 5f, center = center)
            }
        }

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    haptics.strongClick(hapticsEnabled)
                    lockedBearing = heading
                },
                colors = ButtonDefaults.buttonColors(containerColor = accents.cyan),
                modifier = Modifier.weight(1f),
            ) {
                Text("Lock Bearing", color = Color(0xFF061018), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = { lockedBearing = null },
                enabled = lockedBearing != null,
                modifier = Modifier.weight(1f),
            ) {
                Text("Clear Target")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricReadoutBox(
                label = "Pitch",
                value = String.format(Locale.US, "%+.1f", orientation.pitchDeg),
                unit = "°",
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Roll",
                value = String.format(Locale.US, "%+.1f", orientation.rollDeg),
                unit = "°",
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Mag Field",
                value = String.format(Locale.US, "%.0f", orientation.magneticStrengthUt),
                unit = "µT",
                accent = accents.amber,
                modifier = Modifier.weight(1f),
            )
        }

        InstrumentCard {
            Text("Calibration Tip", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Move your phone in a figure-8 motion away from magnets, steel frames, or charging pads for maximum heading accuracy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun BubbleLevelToolContent(
    isAvailable: Boolean,
    sensorDelayUs: Int,
    offsetX: Float,
    offsetY: Float,
    onSaveOffsets: (Float, Float) -> Unit,
    haptics: HapticController,
    hapticsEnabled: Boolean,
) {
    val context = LocalContext.current
    val accents = SensorKitTheme.accents

    if (!isAvailable) {
        Column(modifier = Modifier.padding(16.dp)) {
            UnavailableSensorBanner(
                title = "Accelerometer Unavailable",
                message = "Bubble Level requires an accelerometer sensor to measure surface tilt.",
            )
        }
        return
    }

    val accel by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_ACCELEROMETER, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    var smoothX by remember { mutableFloatStateOf(0f) }
    var smoothY by remember { mutableFloatStateOf(0f) }
    var wasLevel by remember { mutableStateOf(false) }

    LaunchedEffect(accel) {
        accel?.let { r ->
            val rawRoll = Math.toDegrees(atan2(r.values[0].toDouble(), r.values[2].toDouble())).toFloat()
            val rawPitch = Math.toDegrees(atan2(r.values[1].toDouble(), r.values[2].toDouble())).toFloat()
            smoothX += 0.22f * (rawRoll - smoothX)
            smoothY += 0.22f * (rawPitch - smoothY)
        }
    }

    val tiltX = (smoothX - offsetX).coerceIn(-90f, 90f)
    val tiltY = (smoothY - offsetY).coerceIn(-90f, 90f)
    val totalTilt = sqrt(tiltX * tiltX + tiltY * tiltY)
    val isLevel = totalTilt < 0.8f

    LaunchedEffect(isLevel) {
        if (isLevel && !wasLevel) {
            haptics.tick(hapticsEnabled)
        }
        wasLevel = isLevel
    }

    val activeColor = if (isLevel) accents.emerald else accents.amber

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusPill(
            label = if (isLevel) "LEVEL LOCKED" else "TILT ${String.format(Locale.US, "%.1f°", totalTilt)}",
            color = activeColor,
            pulsing = isLevel,
        )

        // 2D Circular Bullseye Vial
        val borderColor = accents.border
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f - 8f
                val c = Offset(size.width / 2f, size.height / 2f)

                drawCircle(color = activeColor.copy(alpha = 0.08f), radius = r, center = c)
                drawCircle(color = borderColor, radius = r, center = c, style = Stroke(3f))
                drawCircle(color = borderColor.copy(alpha = 0.55f), radius = r * 0.6f, center = c, style = Stroke(1.5f))
                drawCircle(color = activeColor.copy(alpha = 0.65f), radius = r * 0.24f, center = c, style = Stroke(2.5f))

                drawLine(borderColor, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1.5f)
                drawLine(borderColor, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1.5f)

                val bx = c.x + (tiltX / 25f).coerceIn(-0.85f, 0.85f) * r * 0.82f
                val by = c.y - (tiltY / 25f).coerceIn(-0.85f, 0.85f) * r * 0.82f
                drawCircle(color = activeColor.copy(alpha = 0.35f), radius = 38f, center = Offset(bx, by))
                drawCircle(color = activeColor, radius = 26f, center = Offset(bx, by))
                drawCircle(color = Color.White.copy(alpha = 0.65f), radius = 8f, center = Offset(bx - 7f, by - 7f))
            }
        }

        // Horizontal Tube Vial
        SpiritVialBar(label = "X-AXIS (ROLL)", angleDeg = tiltX, isLevel = abs(tiltX) < 0.8f, color = activeColor)
        SpiritVialBar(label = "Y-AXIS (PITCH)", angleDeg = tiltY, isLevel = abs(tiltY) < 0.8f, color = activeColor)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricReadoutBox(
                label = "Roll X",
                value = String.format(Locale.US, "%+.2f", tiltX),
                unit = "°",
                accent = activeColor,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Pitch Y",
                value = String.format(Locale.US, "%+.2f", tiltY),
                unit = "°",
                accent = activeColor,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    haptics.strongClick(hapticsEnabled)
                    onSaveOffsets(smoothX, smoothY)
                },
                colors = ButtonDefaults.buttonColors(containerColor = accents.emerald),
                modifier = Modifier.weight(1f),
            ) {
                Text("Zero Surface", color = Color(0xFF041F17), fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = { onSaveOffsets(0f, 0f) },
                modifier = Modifier.weight(1f),
            ) {
                Text("Reset Cal")
            }
        }
    }
}

@Composable
private fun SpiritVialBar(label: String, angleDeg: Float, isLevel: Boolean, color: Color) {
    val accents = SensorKitTheme.accents
    val barColor = if (isLevel) accents.emerald else color
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                String.format(Locale.US, "%+.1f°", angleDeg),
                style = MaterialTheme.typography.labelSmall,
                color = barColor,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(50))
                .background(accents.surfaceElevated)
        ) {
            val mid = size.width / 2f
            val cy = size.height / 2f
            val bubbleW = 48f
            val offset = (angleDeg / 25f).coerceIn(-1f, 1f) * (size.width / 2f - bubbleW / 2f - 8f)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(mid + offset - bubbleW / 2f, 6f),
                size = Size(bubbleW, size.height - 12f),
                cornerRadius = CornerRadius(50f, 50f),
            )
            // Center tick marks
            drawLine(Color.White.copy(alpha = 0.7f), Offset(mid - 26f, 0f), Offset(mid - 26f, size.height), 2f)
            drawLine(Color.White.copy(alpha = 0.7f), Offset(mid + 26f, 0f), Offset(mid + 26f, size.height), 2f)
        }
    }
}

@Composable
fun InclinometerToolContent(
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
                title = "Accelerometer Unavailable",
                message = "Protractor requires an accelerometer to calculate edge inclination.",
            )
        }
        return
    }

    val accel by remember(context, sensorDelayUs) {
        SensorFlowFactory.observeSensor(context, Sensor.TYPE_ACCELEROMETER, sensorDelayUs)
    }.collectAsStateWithLifecycle(initialValue = null)

    var frozen by remember { mutableStateOf(false) }
    var heldAngle by remember { mutableFloatStateOf(0f) }

    val liveAngle = accel?.let { r ->
        Math.toDegrees(atan2(r.values[0].toDouble(), r.values[1].toDouble())).toFloat()
    } ?: 0f

    val displayedAngle = if (frozen) heldAngle else liveAngle
    val gradePercent = (tan(Math.toRadians(displayedAngle.coerceIn(-85f, 85f).toDouble())) * 100.0).toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusPill(
            label = if (frozen) "HOLDING READING" else "LIVE SLOPE",
            color = if (frozen) accents.coral else accents.amber,
            pulsing = !frozen,
        )

        Text(
            text = String.format(Locale.US, "%.1f°", abs(displayedAngle)),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 58.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )

        val borderColor = accents.border
        val amber = accents.amber
        val cyan = accents.cyan

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                val radius = minOf(size.width / 2f, size.height) - 10f
                val origin = Offset(size.width / 2f, size.height - 16f)

                drawArc(
                    color = borderColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(origin.x - radius, origin.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 4f),
                )

                for (deg in 0..180 step 10) {
                    val rad = Math.toRadians((180 + deg).toDouble())
                    val isMajor = deg % 30 == 0
                    val innerR = radius - if (isMajor) 24f else 12f
                    drawLine(
                        color = if (deg == 90) cyan else borderColor,
                        start = Offset(origin.x + cos(rad).toFloat() * radius, origin.y + sin(rad).toFloat() * radius),
                        end = Offset(origin.x + cos(rad).toFloat() * innerR, origin.y + sin(rad).toFloat() * innerR),
                        strokeWidth = if (isMajor) 4f else 2f,
                        cap = StrokeCap.Round,
                    )
                }

                // Active slope arm
                val armRad = Math.toRadians((-90.0 + displayedAngle.coerceIn(-90f, 90f)))
                drawLine(
                    color = amber,
                    start = origin,
                    end = Offset(origin.x + cos(armRad).toFloat() * (radius - 6f), origin.y + sin(armRad).toFloat() * (radius - 6f)),
                    strokeWidth = 7f,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = amber, radius = 12f, center = origin)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricReadoutBox(
                label = "Slope Grade",
                value = String.format(Locale.US, "%.1f", abs(gradePercent)),
                unit = "%",
                accent = accents.amber,
                modifier = Modifier.weight(1f),
            )
            MetricReadoutBox(
                label = "Complement",
                value = String.format(Locale.US, "%.1f", (90f - abs(displayedAngle)).coerceAtLeast(0f)),
                unit = "°",
                accent = accents.cyan,
                modifier = Modifier.weight(1f),
            )
        }

        Button(
            onClick = {
                haptics.strongClick(hapticsEnabled)
                if (!frozen) heldAngle = liveAngle
                frozen = !frozen
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (frozen) accents.coral else accents.amber,
            ),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(
                if (frozen) "Release Hold (Resume Live)" else "Hold Angle",
                color = Color(0xFF0A0A0A),
                fontWeight = FontWeight.SemiBold,
            )
        }

        InstrumentCard {
            Text("Usage", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Align the side edge of your phone along stairs, ramps, roofs, or frames to read exact tilt angle and percent grade.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
