package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PrayerTimeUtils
import com.example.ui.qibla.rememberCompassReading
import com.example.ui.theme.JetBrainsMono
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
    cityName: String,
    districtName: String,
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    val reading by rememberCompassReading(latitude, longitude)
    val qiblaAngle = remember(latitude, longitude) {
        PrayerTimeUtils.calculateQiblaAngle(latitude, longitude)
    }
    val distanceKm = remember(latitude, longitude) {
        PrayerTimeUtils.distanceToKaabaKm(latitude, longitude)
    }

    // Signed shortest difference (-180..+180) from device heading to Qibla
    val relativeAngle = remember(reading.azimuthDegrees, qiblaAngle) {
        var diff = qiblaAngle - reading.azimuthDegrees
        while (diff > 180f) diff -= 360f
        while (diff < -180f) diff += 360f
        diff
    }

    val isAligned = reading.sensorAvailable && abs(relativeAngle) <= 5f
    val haptic = LocalHapticFeedback.current
    var wasAligned by remember { mutableStateOf(false) }

    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val ringColor by animateColorAsState(
        targetValue = if (isAligned) primaryColor else outlineColor,
        label = "qibla_ring"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 520.dp)
    ) {
        Text(
            text = stringResource(R.string.qibla_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "$cityName · $districtName",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Alignment status badge
        Surface(
            color = if (isAligned) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(50.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isAligned) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                    contentDescription = null,
                    tint = if (isAligned) primaryColor else secondaryColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = when {
                        !reading.sensorAvailable -> "Sensör yok · Kuzeyden ${qiblaAngle.roundToInt()}°"
                        isAligned -> stringResource(R.string.qibla_aligned)
                        relativeAngle > 0 -> "${stringResource(R.string.qibla_turn_right)} (${abs(relativeAngle).roundToInt()}°)"
                        else -> "${stringResource(R.string.qibla_turn_left)} (${abs(relativeAngle).roundToInt()}°)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isAligned) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Custom Canvas Qibla Compass
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .aspectRatio(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 12f

                // Dial face
                drawCircle(color = surfaceColor, radius = radius, center = center)
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (isAligned) 8f else 4f)
                )

                // Alignment subtle glow ring
                if (isAligned) {
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.14f),
                        radius = radius - 10f,
                        center = center
                    )
                }

                // Rotate dial ticks relative to true north
                rotate(degrees = -reading.azimuthDegrees, pivot = center) {
                    for (deg in 0 until 360 step 5) {
                        val rad = Math.toRadians(deg.toDouble() - 90.0)
                        val isCardinal = deg % 90 == 0
                        val isMajor = deg % 30 == 0
                        val innerR = when {
                            isCardinal -> radius - 26f
                            isMajor -> radius - 18f
                            else -> radius - 10f
                        }
                        val start = Offset(
                            center.x + (innerR * cos(rad)).toFloat(),
                            center.y + (innerR * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + (radius * cos(rad)).toFloat(),
                            center.y + (radius * sin(rad)).toFloat()
                        )
                        drawLine(
                            color = when {
                                deg == 0 -> secondaryColor
                                isCardinal -> onSurfaceColor
                                isMajor -> onSurfaceColor.copy(alpha = 0.55f)
                                else -> outlineColor
                            },
                            start = start,
                            end = end,
                            strokeWidth = if (isCardinal) 5f else if (isMajor) 3f else 1.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Qibla needle arrow (points directly to Kaaba relative to device top)
                rotate(degrees = relativeAngle, pivot = center) {
                    val tipY = center.y - radius + 34f
                    val arrowPath = Path().apply {
                        moveTo(center.x, tipY)
                        lineTo(center.x - 18f, tipY + 46f)
                        lineTo(center.x, tipY + 34f)
                        lineTo(center.x + 18f, tipY + 46f)
                        close()
                    }
                    drawPath(
                        path = arrowPath,
                        color = if (isAligned) primaryColor else secondaryColor
                    )
                    drawLine(
                        color = if (isAligned) primaryColor else secondaryColor,
                        start = Offset(center.x, center.y),
                        end = Offset(center.x, tipY + 34f),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )
                    // Counterweight tail
                    drawLine(
                        color = outlineColor,
                        start = Offset(center.x, center.y),
                        end = Offset(center.x, center.y + radius * 0.42f),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }

                // Center pivot
                drawCircle(color = primaryColor, radius = 14f, center = center)
                drawCircle(color = surfaceColor, radius = 6f, center = center)
            }

            // Static cardinal/reference marker at top
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 44.dp)
            ) {
                Text(
                    text = String.format(Locale("tr", "TR"), "%.1f°", qiblaAngle),
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "KABE",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryColor
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Info Metric Cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            QiblaStatCard(
                label = stringResource(R.string.qibla_angle_label),
                value = String.format(Locale("tr", "TR"), "%.1f°", qiblaAngle),
                modifier = Modifier.weight(1f)
            )
            QiblaStatCard(
                label = stringResource(R.string.qibla_heading_label),
                value = if (reading.sensorAvailable) "${reading.azimuthDegrees.roundToInt()}°" else "—",
                modifier = Modifier.weight(1f)
            )
            QiblaStatCard(
                label = stringResource(R.string.qibla_distance_label),
                value = "${distanceKm.roundToInt()} km",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = if (reading.sensorAvailable) {
                        stringResource(R.string.qibla_calibration_hint)
                    } else {
                        stringResource(R.string.qibla_sensor_missing)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}

@Composable
private fun QiblaStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
