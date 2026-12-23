package com.sihamalislam.quran.features.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.ui.AdhanSoundCard
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val audioPrefs by viewModel.audioPreferences.collectAsStateWithLifecycle()
    val prayerPrefs by viewModel.prayerPreferences.collectAsStateWithLifecycle()
    val adhanMessage by viewModel.adhanMessage.collectAsStateWithLifecycle()
    val customAdhanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importCustomAdhan(uri)
    }
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val accentColor = if (extended.isDarkSurface) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val context = LocalContext.current

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                title = {
                    Text(strings.settingsTitle, style = MaterialTheme.typography.titleLarge)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("settings_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Language selector (Arabic / English)
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Language,
                        title = strings.languageSection,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_language_card")
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppLanguage.entries.forEach { language ->
                                FilterChip(
                                    selected = prefs.appLanguage == language,
                                    onClick = { viewModel.setLanguage(language) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_language_${language.name.lowercase()}"),
                                    label = {
                                        Text(
                                            if (strings.isEnglish) language.englishLabel else language.arabicLabel
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Theme selector (System / Light / Dark / Warm Night)
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Palette,
                        title = strings.themeSection,
                        accentColor = accentColor
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReadingThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = prefs.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_theme_${mode.name.lowercase()}"),
                                    label = { Text(strings.themeModeLabel(mode)) }
                                )
                            }
                        }
                    }
                }

                // Hijri date offset + automatic night mode
                item {
                    var showHijriDialog by remember { mutableStateOf(false) }
                    val hijriStateLabel = when {
                        prayerPrefs.hijriDayOffset > 0 -> strings.hijriOneDayAhead
                        prayerPrefs.hijriDayOffset < 0 -> strings.hijriOneDayBehind
                        else -> strings.hijriOffsetNone
                    }
                    SettingsCard(
                        icon = Icons.Rounded.NightsStay,
                        title = strings.hijriAndNightSection,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_hijri_night_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showHijriDialog = true }
                                .testTag("settings_hijri_offset_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = strings.hijriDateRowLabel,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = strings.hijriDateRowSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = hijriStateLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = accentColor,
                                modifier = Modifier.testTag("settings_hijri_offset_value")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                            ) {
                                Text(
                                    text = strings.autoNightModeTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.autoNightModeSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prayerPrefs.autoNightMode,
                                onCheckedChange = { checked -> viewModel.setAutoNightMode(checked) },
                                modifier = Modifier.testTag("settings_auto_night_mode_switch")
                            )
                        }

                        if (showHijriDialog) {
                            AlertDialog(
                                onDismissRequest = { showHijriDialog = false },
                                title = { Text(strings.hijriDateDialogTitle) },
                                text = {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(1, 0, -1).forEach { offset ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        viewModel.setHijriOffset(offset)
                                                        showHijriDialog = false
                                                    }
                                                    .testTag("settings_hijri_option_$offset"),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = when {
                                                        offset > 0 -> strings.hijriOneDayAhead
                                                        offset < 0 -> strings.hijriOneDayBehind
                                                        else -> strings.hijriOffsetNone
                                                    },
                                                    style = MaterialTheme.typography.bodyLarge
                                                )
                                                RadioButton(
                                                    selected = prayerPrefs.hijriDayOffset == offset,
                                                    onClick = {
                                                        viewModel.setHijriOffset(offset)
                                                        showHijriDialog = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                },
                                confirmButton = {
                                    TextButton(onClick = { showHijriDialog = false }) {
                                        Text(strings.doneButton)
                                    }
                                }
                            )
                        }
                    }
                }

                // 3 Ayah Font Size Presets
                item {
                    SettingsCard(
                        icon = Icons.Rounded.FormatSize,
                        title = strings.fontSizeSectionTitle,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_font_size_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ReadingFontSizePreset.entries.forEach { preset ->
                                val label = when (preset) {
                                    ReadingFontSizePreset.SMALL -> strings.fontSizeSmallLabel
                                    ReadingFontSizePreset.MEDIUM -> strings.fontSizeMediumLabel
                                    ReadingFontSizePreset.LARGE -> strings.fontSizeLargeLabel
                                }
                                FilterChip(
                                    selected = prefs.fontSizePreset == preset,
                                    onClick = { viewModel.setFontSizePreset(preset) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_font_size_${preset.name.lowercase()}"),
                                    label = {
                                        Text("$label (${preset.sizeSp.toInt()})")
                                    }
                                )
                            }
                        }
                    }
                }

                // Reciter & Tap-to-Play Ayah in Reader
                item {
                    SettingsCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = strings.reciterAndReaderSection,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_reciter_audio_card")
                    ) {
                        Text(
                            text = strings.chooseReciterLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RecitersCatalog.reciters.forEach { reciter ->
                                FilterChip(
                                    selected = audioPrefs.reciterId == reciter.id,
                                    onClick = { viewModel.selectReciter(reciter.id) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_reciter_${reciter.id}"),
                                    label = { Text(reciter.nameArabic) }
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = strings.tapToPlayTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.tapToPlaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.tapToPlayAyahEnabled,
                                onCheckedChange = viewModel::setTapToPlayAyahEnabled,
                                modifier = Modifier.testTag("settings_tap_to_play_switch")
                            )
                        }
                    }
                }

                // Daily Memorization Review Reminder
                item {
                    SettingsCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.reminderSection,
                        accentColor = accentColor
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.reminderToggleTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.reminderToggleSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prefs.memorizationReminderEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !hasNotificationPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    }
                                    viewModel.updateReminder(
                                        enabled = checked,
                                        hour = prefs.memorizationReminderHour,
                                        minute = prefs.memorizationReminderMinute
                                    )
                                },
                                modifier = Modifier.testTag("settings_reminder_switch")
                            )
                        }

                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.notificationPermissionNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.grantPermission)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.reminderTimeLabel,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%02d:%02d",
                                    prefs.memorizationReminderHour,
                                    prefs.memorizationReminderMinute
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.testTag("settings_reminder_time_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimePartAdjuster(
                                label = "الساعة",
                                value = prefs.memorizationReminderHour,
                                onDecrement = {
                                    val nextHour = (prefs.memorizationReminderHour + 23) % 24
                                    viewModel.updateReminder(
                                        enabled = prefs.memorizationReminderEnabled,
                                        hour = nextHour,
                                        minute = prefs.memorizationReminderMinute
                                    )
                                },
                                onIncrement = {
                                    val nextHour = (prefs.memorizationReminderHour + 1) % 24
                                    viewModel.updateReminder(
                                        enabled = prefs.memorizationReminderEnabled,
                                        hour = nextHour,
                                        minute = prefs.memorizationReminderMinute
                                    )
                                },
                                tagPrefix = "reminder_hour",
                                modifier = Modifier.weight(1f)
                            )
                            TimePartAdjuster(
                                label = "الدقيقة",
                                value = prefs.memorizationReminderMinute,
                                onDecrement = {
                                    val nextMin = (prefs.memorizationReminderMinute + 45) % 60
                                    viewModel.updateReminder(
                                        enabled = prefs.memorizationReminderEnabled,
                                        hour = prefs.memorizationReminderHour,
                                        minute = nextMin
                                    )
                                },
                                onIncrement = {
                                    val nextMin = (prefs.memorizationReminderMinute + 15) % 60
                                    viewModel.updateReminder(
                                        enabled = prefs.memorizationReminderEnabled,
                                        hour = prefs.memorizationReminderHour,
                                        minute = nextMin
                                    )
                                },
                                tagPrefix = "reminder_min",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Adhan sound selection
                item {
                    AdhanSoundCard(
                        selected = AdhanSound.fromId(prayerPrefs.adhanSoundId),
                        onSelect = viewModel::setAdhanSound,
                        onPreview = viewModel::previewAdhan,
                        isEnglish = strings.isEnglish,
                        modifier = Modifier.testTag("settings_adhan_sound_card"),
                        customName = prayerPrefs.customAdhanDisplayName,
                        onPickCustom = {
                            runCatching { customAdhanLauncher.launch(arrayOf("audio/*")) }
                        },
                        onClearCustom = viewModel::clearCustomAdhan,
                        message = adhanMessage
                    )
                }

                // Prayer Time (Adhan) Notifications
                item {
                    SettingsCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.prayerNotificationsSection,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_prayer_notifications_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = strings.prayerNotificationsToggleTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = strings.prayerNotificationsToggleSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = prayerPrefs.notificationsEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !hasNotificationPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    }
                                    viewModel.setPrayerNotificationsEnabled(checked)
                                },
                                modifier = Modifier.testTag("settings_prayer_notifications_switch")
                            )
                        }

                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.notificationPermissionNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            notificationPermissionLauncher.launch(
                                                Manifest.permission.POST_NOTIFICATIONS
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.grantPermission)
                                    }
                                }
                            }
                        }

                        Text(
                            text = strings.prayerNotifySelectLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrayerType.dailyObligatoryPrayers.forEach { prayer ->
                                val active = prayerPrefs.isPrayerToggleActive(prayer)
                                FilterChip(
                                    selected = active,
                                    enabled = prayerPrefs.notificationsEnabled,
                                    onClick = {
                                        viewModel.setPrayerNotificationEnabled(prayer, !active)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_prayer_notify_${prayer.name.lowercase()}"),
                                    label = { Text(strings.prayerName(prayer)) }
                                )
                            }
                        }
                    }
                }

                // Privacy & Offline Source
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Shield,
                        title = strings.privacySectionTitle,
                        accentColor = accentColor
                    ) {
                        Text(
                            text = strings.privacyNoticeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // About the App & Tafsir Attribution
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Info,
                        title = strings.aboutAppSectionTitle,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_about_card")
                    ) {
                        Text(
                            text = strings.aboutAppBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Text(
                            text = strings.tafsirAttributionLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("about_tafsir_attribution_text")
                        )
                    }
                }

                // Developer Info
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Person,
                        title = strings.developerSectionTitle,
                        accentColor = accentColor,
                        modifier = Modifier.testTag("settings_developer_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.developerNameLabel, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = strings.developerNameValue,
                                style = MaterialTheme.typography.titleMedium,
                                color = accentColor
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.developerEmailLabel, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = strings.developerEmailValue,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun TimePartAdjuster(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_dec")
            ) {
                Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(label, style = MaterialTheme.typography.labelSmall)
                Text(
                    text = String.format(Locale.US, "%02d", value),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onIncrement,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${tagPrefix}_inc")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
            }
        }
    }
}
