package com.sihamalislam.quran.features.prayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.domain.model.PrayerOffsets
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType

/** بطاقة حالة إذن المنبه الدقيق، مع زر يفتح شاشة النظام لطلبه. */
@Composable
fun ExactAlarmCard(
    canScheduleExact: Boolean,
    onOpenSettings: () -> Unit,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exact_alarm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (canScheduleExact) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isEnglish) "Exact alarms" else "المنبه الدقيق",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (canScheduleExact) {
                    if (isEnglish) {
                        "Allowed. Prayer alerts fire at the exact minute."
                    } else {
                        "مفعّل. تنبيهات الصلاة بتضبط في نفس الدقيقة."
                    }
                } else {
                    if (isEnglish) {
                        "Not allowed. Android may delay prayer alerts by minutes. Allow it so the adhan starts on time."
                    } else {
                        "غير مفعّل. أندرويد ممكن يأخر تنبيه الصلاة دقايق. اسمح بالمنبه الدقيق عشان الأذان يبدأ في وقته."
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!canScheduleExact) {
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("exact_alarm_allow_button")
                ) {
                    Text(
                        text = if (isEnglish) "Allow exact alarms" else "اسمح بالمنبه الدقيق",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** اختيار صوت الأذان من التسجيلات المضمّنة، أو إسكاته. */
@Composable
fun AdhanSoundCard(
    selected: AdhanSound,
    onSelect: (AdhanSound) -> Unit,
    onPreview: (AdhanSound) -> Unit,
    isEnglish: Boolean,
    modifier: Modifier = Modifier,
    title: String? = null,
    customName: String? = null,
    onPickCustom: () -> Unit = {},
    onClearCustom: () -> Unit = {},
    message: String? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("adhan_sound_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title ?: if (isEnglish) "Adhan sound" else "صوت الأذان",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isEnglish) {
                    "Pick the recording that plays at prayer time."
                } else {
                    "اختار التسجيل اللي يشتغل وقت الصلاة."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AdhanSound.selectable.forEach { sound ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("adhan_option_${sound.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == sound,
                        onClick = { onSelect(sound) }
                    )
                    Text(
                        text = if (isEnglish) sound.englishName else sound.arabicName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (sound.hasAudio) {
                        IconButton(
                            onClick = { onPreview(sound) },
                            modifier = Modifier.testTag("adhan_preview_${sound.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = if (isEnglish) "Preview" else "تجربة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Text(
                text = if (isEnglish) "From your phone" else "من جهازك",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = if (isEnglish) {
                    "Pick any audio file on your phone and the app keeps its own copy, so it still works if you delete the original."
                } else {
                    "اختار أي ملف صوتي من تليفونك، والتطبيق بيحفظ نسخة عنده فبتفضل شغالة حتى لو مسحت الأصل."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("adhan_option_custom"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == AdhanSound.CUSTOM,
                    onClick = onPickCustom
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customName
                            ?: if (isEnglish) "No file chosen yet" else "مفيش ملف مختار",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (customName != null) {
                    IconButton(
                        onClick = { onPreview(AdhanSound.CUSTOM) },
                        modifier = Modifier.testTag("adhan_preview_custom")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = if (isEnglish) "Preview" else "تجربة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onPickCustom,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("adhan_pick_custom_button")
                ) {
                    Text(
                        text = if (isEnglish) "Choose a file" else "اختر من جهازك",
                        fontWeight = FontWeight.Bold
                    )
                }
                if (customName != null) {
                    TextButton(
                        onClick = onClearCustom,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("adhan_clear_custom_button")
                    ) {
                        Text(text = if (isEnglish) "Remove" else "امسح الملف")
                    }
                }
            }

            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** تعديل يدوي بالدقائق لكل صلاة. */
@Composable
fun PrayerOffsetsCard(
    offsets: PrayerOffsets,
    labelFor: (PrayerType) -> String,
    onOffsetChange: (PrayerType, Int) -> Unit,
    onReset: () -> Unit,
    isEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val prayers = listOf(
        PrayerType.FAJR,
        PrayerType.DHUHR,
        PrayerType.ASR,
        PrayerType.MAGHRIB,
        PrayerType.ISHA
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_offsets_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isEnglish) "Manual offsets" else "تعديل يدوي للدقايق",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isEnglish) {
                    "Add or subtract minutes from each prayer if your mosque differs."
                } else {
                    "زوّد أو قلّل دقايق لكل صلاة لو توقيت جامعك مختلف."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            prayers.forEach { prayer ->
                val value = offsets.forPrayer(prayer)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("offset_row_${prayer.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = labelFor(prayer),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onOffsetChange(prayer, value - 1) },
                        modifier = Modifier.testTag("offset_minus_${prayer.name.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "ناقص دقيقة")
                    }
                    Text(
                        text = if (value > 0) "+$value" else value.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("offset_value_${prayer.name.lowercase()}")
                    )
                    IconButton(
                        onClick = { onOffsetChange(prayer, value + 1) },
                        modifier = Modifier.testTag("offset_plus_${prayer.name.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "زوّد دقيقة")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onReset,
                    enabled = !offsets.isDefault,
                    modifier = Modifier.testTag("offset_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isEnglish) "Reset" else "إرجاع للصفر",
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}
