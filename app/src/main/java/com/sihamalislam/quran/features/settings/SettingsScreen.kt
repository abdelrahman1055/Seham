package com.sihamalislam.quran.features.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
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
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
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
                // Language toggle
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Language,
                        title = strings.languageSection
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = prefs.appLanguage == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_lang_${lang.name.lowercase()}"),
                                    label = {
                                        Text(
                                            if (lang == AppLanguage.ARABIC_EG) lang.arabicLabel else lang.englishLabel
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Theme selector
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Palette,
                        title = strings.themeSection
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
                                    modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                                    label = { Text(strings.themeModeLabel(mode)) }
                                )
                            }
                        }
                    }
                }

                // Daily Memorization Review Reminder
                item {
                    SettingsCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = strings.reminderSection
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                shape = RoundedCornerShape(12.dp),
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
                                        }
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
                                    "%02d:%02d",
                                    prefs.memorizationReminderHour,
                                    prefs.memorizationReminderMinute
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("settings_reminder_time_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TimePartAdjuster(
                                label = if (strings.isEnglish) "Hour" else "الساعة",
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
                                label = if (strings.isEnglish) "Min" else "الدقيقة",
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

                // Privacy & Offline Source
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Shield,
                        title = strings.privacySectionTitle
                    ) {
                        Text(
                            text = strings.privacyNoticeBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Developer Info
                item {
                    SettingsCard(
                        icon = Icons.Rounded.Person,
                        title = strings.developerSectionTitle,
                        modifier = Modifier.testTag("settings_developer_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.developerNameLabel, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = strings.developerNameValue,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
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
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                    tint = MaterialTheme.colorScheme.primary,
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
        shape = RoundedCornerShape(12.dp),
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
                    text = String.format("%02d", value),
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
