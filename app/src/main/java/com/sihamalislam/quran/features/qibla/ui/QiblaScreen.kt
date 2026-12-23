package com.sihamalislam.quran.features.qibla.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    viewModel: QiblaViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val isDark = extended.isDarkSurface

    val needleRotation by animateFloatAsState(
        targetValue = -state.currentHeading,
        animationSpec = tween(durationMillis = 150),
        label = "compass_rotation"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("qibla_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.qiblaTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("qibla_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // City & Coordinates Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(SihamPalette.PrimaryEmerald.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = SihamPalette.PrimaryEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        val displayCityName = if (strings.isEnglish && state.cityName == "الموقع الحالي (GPS)") {
                            "Current Location (GPS)"
                        } else {
                            state.cityName
                        }
                        val bearingFormatted = String.format(Locale.US, "%.1f°", state.qiblaBearing)
                        Column {
                            Text(
                                text = displayCityName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.qiblaBearingLabel(bearingFormatted),
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.goldAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                            val declinationText = String.format(Locale.US, "%+.1f°", state.declinationDegrees)
                            Text(
                                text = if (strings.isEnglish) {
                                    "Magnetic declination corrected: $declinationText"
                                } else {
                                    "تصحيح الانحراف المغناطيسي: $declinationText"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("qibla_declination_text")
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.distanceToKaabaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.distanceKmFormat(state.distanceKm.toInt()),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SihamPalette.PrimaryEmerald
                        )
                    }
                }
            }

            // Magnetic Interference / Calibration Warning
            AnimatedVisibility(visible = state.isCalibrationNeeded) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = SihamPalette.ErrorLight.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SihamPalette.ErrorLight.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = SihamPalette.ErrorLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.qiblaCalibrationWarning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Compass Dial
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .testTag("compass_dial_box"),
                contentAlignment = Alignment.Center
            ) {
                // Background Glow when Facing Qibla
                val glowColor by animateColorAsState(
                    targetValue = if (state.isFacingQibla) SihamPalette.PrimaryEmerald.copy(alpha = 0.25f) else Color.Transparent,
                    label = "glow_color"
                )

                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .clip(CircleShape)
                        .background(glowColor)
                )

                // Rotating Compass Dial
                CompassCanvas(
                    rotationDegrees = needleRotation,
                    qiblaBearing = state.qiblaBearing.toFloat(),
                    isFacing = state.isFacingQibla,
                    goldColor = extended.goldAccent,
                    emeraldColor = SihamPalette.PrimaryEmerald,
                    isDark = isDark
                )

                // Center Kaaba Emblem
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.isFacingQibla) SihamPalette.PrimaryEmerald else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = 2.dp,
                            color = if (state.isFacingQibla) extended.goldAccent else extended.ornamentBorder,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🕋",
                        fontSize = 24.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Alignment Status Banner
            val statusCardBorder = if (state.isFacingQibla) extended.goldAccent else extended.ornamentBorder
            val statusCardBg = if (state.isFacingQibla) {
                SihamPalette.PrimaryEmerald.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.surface
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("qibla_status_banner"),
                shape = RoundedCornerShape(16.dp),
                color = statusCardBg,
                border = androidx.compose.foundation.BorderStroke(1.5.dp, statusCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.isFacingQibla) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extended.goldAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = strings.qiblaFacingTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldAccent
                            )
                        }
                        Text(
                            text = strings.qiblaFacingSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else if (!state.isSensorAvailable) {
                        val displayCityName = if (strings.isEnglish && state.cityName == "الموقع الحالي (GPS)") {
                            "Current Location (GPS)"
                        } else {
                            state.cityName
                        }
                        val bearingFormatted = String.format(Locale.US, "%.1f°", state.qiblaBearing)
                        Text(
                            text = strings.qiblaNoSensorTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SihamPalette.ErrorLight
                        )
                        Text(
                            text = strings.qiblaNoSensorBody(displayCityName, bearingFormatted),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val absDev = kotlin.math.abs(state.deviation).toInt()
                        Text(
                            text = strings.qiblaTurnPrompt(state.deviation > 0, absDev),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.qiblaAlignHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassCanvas(
    rotationDegrees: Float,
    qiblaBearing: Float,
    isFacing: Boolean,
    goldColor: Color,
    emeraldColor: Color,
    isDark: Boolean
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .rotate(rotationDegrees)
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) - 16.dp.toPx()

        // Outer Compass Ring
        drawCircle(
            color = if (isDark) Color(0xFF243B33) else Color(0xFFDFD7C5),
            radius = radius,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )

        drawCircle(
            color = if (isFacing) emeraldColor.copy(alpha = 0.3f) else Color.Transparent,
            radius = radius - 6.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // Draw 36 tick marks (every 10 degrees)
        for (i in 0 until 36) {
            val angle = Math.toRadians((i * 10).toDouble())
            val isMajor = i % 9 == 0
            val tickLen = if (isMajor) 14.dp.toPx() else 7.dp.toPx()
            val startR = radius - tickLen
            val endR = radius

            val startX = center.x + startR * sin(angle).toFloat()
            val startY = center.y - startR * cos(angle).toFloat()
            val endX = center.x + endR * sin(angle).toFloat()
            val endY = center.y - endR * cos(angle).toFloat()

            drawLine(
                color = if (isMajor) emeraldColor else Color.Gray.copy(alpha = 0.5f),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx()
            )
        }

        // Draw Kaaba Pointer on the Ring (fixed at qiblaBearing relative to North)
        val qiblaRad = Math.toRadians(qiblaBearing.toDouble())
        val qiblaX = center.x + (radius - 12.dp.toPx()) * sin(qiblaRad).toFloat()
        val qiblaY = center.y - (radius - 12.dp.toPx()) * cos(qiblaRad).toFloat()

        drawCircle(
            color = goldColor,
            radius = 10.dp.toPx(),
            center = Offset(qiblaX, qiblaY)
        )

        // Draw Needle pointing to Kaaba
        rotate(degrees = qiblaBearing, pivot = center) {
            val needlePath = Path().apply {
                moveTo(center.x, center.y - radius + 24.dp.toPx())
                lineTo(center.x - 8.dp.toPx(), center.y - 30.dp.toPx())
                lineTo(center.x + 8.dp.toPx(), center.y - 30.dp.toPx())
                close()
            }
            drawPath(
                path = needlePath,
                color = if (isFacing) emeraldColor else goldColor
            )

            // North Pointer (Red triangle at top)
            val northPath = Path().apply {
                moveTo(center.x, center.y - radius + 4.dp.toPx())
                lineTo(center.x - 5.dp.toPx(), center.y - radius + 18.dp.toPx())
                lineTo(center.x + 5.dp.toPx(), center.y - radius + 18.dp.toPx())
                close()
            }
            drawPath(
                path = northPath,
                color = Color(0xFFD32F2F)
            )
        }
    }
}
