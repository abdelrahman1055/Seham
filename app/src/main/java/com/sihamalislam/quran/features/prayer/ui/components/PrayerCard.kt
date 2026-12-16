package com.sihamalislam.quran.features.prayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.features.prayer.domain.model.City
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerTimes
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import java.time.LocalTime
import java.util.Locale

@Composable
fun HomePrayerTimesCard(
    city: City,
    todayTimes: PrayerTimes?,
    nextInfo: NextPrayerInfo?,
    onOpenPrayerScreen: () -> Unit,
    onOpenQibla: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val isDark = extended.isDarkSurface

    val cardGradient = if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF132B24),
                Color(0xFF0F1E19)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFE8F4F0),
                Color(0xFFD8ECE5)
            )
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPrayerScreen)
            .testTag("home_prayer_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .border(
                    width = 1.dp,
                    color = extended.goldAccent.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Location, Hijri Date & Qibla button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(SihamPalette.PrimaryEmerald.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = SihamPalette.PrimaryEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            val displayCityName = if (strings.isEnglish && city.id == "gps_location" && city.arabicName == "الموقع الحالي (GPS)") {
                                "Current Location (GPS)"
                            } else {
                                city.arabicName
                            }
                            Text(
                                text = displayCityName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            todayTimes?.let {
                                Text(
                                    text = it.hijriDateText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.goldAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Qibla Shortcut Pill
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenQibla)
                            .testTag("home_qibla_button"),
                        color = extended.goldAccent.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = strings.qiblaShortButton,
                                tint = extended.goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.qiblaShortButton,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = extended.goldAccent
                            )
                        }
                    }
                }

                // Next Prayer Countdown Banner
                if (nextInfo != null) {
                    val remainingText = formatRemainingDuration(nextInfo.remainingMillis, strings.isEnglish)
                    val nextPrayerName = strings.prayerName(nextInfo.nextPrayer)
                    val nextPrayerTimeFormatted = formatTime12h(nextInfo.nextPrayerTime, strings.isEnglish)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = SihamPalette.PrimaryEmerald.copy(alpha = if (isDark) 0.25f else 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = SihamPalette.PrimaryEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${strings.nextPrayerLabel}: $nextPrayerName ($nextPrayerTimeFormatted)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = strings.remainingInLabel(remainingText),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SihamPalette.PrimaryEmerald
                            )
                        }
                    }
                }

                // Horizontal Prayers Row
                if (todayTimes != null) {
                    val prayers = listOf(
                        Triple(PrayerType.FAJR, todayTimes.fajr, Icons.Rounded.NightsStay),
                        Triple(PrayerType.SUNRISE, todayTimes.sunrise, Icons.Rounded.WbTwilight),
                        Triple(PrayerType.DHUHR, todayTimes.dhuhr, Icons.Rounded.WbSunny),
                        Triple(PrayerType.ASR, todayTimes.asr, Icons.Rounded.WbCloudy),
                        Triple(PrayerType.MAGHRIB, todayTimes.maghrib, Icons.Rounded.WbTwilight),
                        Triple(PrayerType.ISHA, todayTimes.isha, Icons.Rounded.NightsStay)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        prayers.forEach { (type, time, icon) ->
                            val isCurrent = nextInfo?.currentPrayer == type
                            val isNext = nextInfo?.nextPrayer == type

                            PrayerItemPill(
                                name = strings.prayerName(type),
                                time = formatTime12h(time, strings.isEnglish),
                                icon = icon,
                                isCurrent = isCurrent,
                                isNext = isNext,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerItemPill(
    name: String,
    time: String,
    icon: ImageVector,
    isCurrent: Boolean,
    isNext: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = LocalSihamExtendedColors.current
    val isDark = extended.isDarkSurface

    val bgColor by animateColorAsState(
        targetValue = when {
            isNext -> extended.goldAccent.copy(alpha = 0.22f)
            isCurrent -> SihamPalette.PrimaryEmerald.copy(alpha = 0.22f)
            else -> Color.Transparent
        },
        label = "prayer_bg"
    )

    val borderColor = when {
        isNext -> extended.goldAccent
        isCurrent -> SihamPalette.PrimaryEmerald
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = if (isNext || isCurrent) 1.5.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
                isNext -> extended.goldAccent
                isCurrent -> SihamPalette.PrimaryEmerald
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isNext || isCurrent) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = time,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (isNext) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

fun formatTime12h(time: LocalTime, isEnglish: Boolean = false): String {
    val h = time.hour
    val m = time.minute
    val period = if (isEnglish) {
        if (h < 12) "AM" else "PM"
    } else {
        if (h < 12) "ص" else "م"
    }
    val displayH = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", displayH, m, period)
}

fun formatRemainingDuration(millis: Long, isEnglish: Boolean = false): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60

    return if (isEnglish) {
        when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    } else {
        when {
            hours > 0 && minutes > 0 -> "$hours س و $minutes د"
            hours > 0 -> "$hours ساعة"
            minutes > 0 -> "$minutes دقيقة"
            else -> "أقل من دقيقة"
        }
    }
}
