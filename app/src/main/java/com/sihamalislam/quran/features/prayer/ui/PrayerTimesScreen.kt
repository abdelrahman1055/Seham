package com.sihamalislam.quran.features.prayer.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.alarm.ExactAlarmPermission
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.ui.components.HomePrayerTimesCard
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerTimesScreen(
    viewModel: PrayerTimesViewModel,
    onNavigateBack: () -> Unit,
    onOpenQibla: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var showCitySheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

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

    val exactAlarmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        // عند العودة من شاشة النظام نعيد قراءة حالة الإذن ونعيد جدولة التنبيهات.
        viewModel.refreshExactAlarmState()
        viewModel.reschedulePrayerAlarms()
    }

    val customAdhanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importCustomAdhan(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.refreshExactAlarmState()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.updateWithGpsLocation(context) { _, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, strings.gpsPermissionDeniedMsg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("prayer_times_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.prayerTimesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prayer_times_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("prayer_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.prayerSettingsContentDesc,
                            tint = extended.goldAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Location Header & Action Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        val displayCityName = if (strings.isEnglish && state.currentCity.id == "gps_location" && state.currentCity.arabicName == "الموقع الحالي (GPS)") {
                            "Current Location (GPS)"
                        } else {
                            state.currentCity.arabicName
                        }
                        Text(
                            text = displayCityName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        state.todayTimes?.let {
                            Text(
                                text = "${it.gregorianDateText} • ${it.hijriDateText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.goldAccent
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // GPS Locate Button
                        IconButton(
                            enabled = !state.isLocatingGps,
                            onClick = {
                                val hasFine = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasFine || hasCoarse) {
                                    viewModel.updateWithGpsLocation(context) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SihamPalette.PrimaryEmerald.copy(alpha = 0.15f))
                                .testTag("prayer_gps_button")
                        ) {
                            if (state.isLocatingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = SihamPalette.PrimaryEmerald
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = strings.gpsLocateContentDesc,
                                    tint = SihamPalette.PrimaryEmerald
                                )
                            }
                        }

                        // Change City Button
                        Button(
                            onClick = { showCitySheet = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("change_city_button")
                        ) {
                            Text(strings.changeCityButton)
                        }
                    }
                }
            }

            // Hero Highlight Card
            item {
                HomePrayerTimesCard(
                    city = state.currentCity,
                    todayTimes = state.todayTimes,
                    nextInfo = state.nextPrayerInfo,
                    onOpenPrayerScreen = {},
                    onOpenQibla = onOpenQibla
                )
            }

            // Detailed List of Prayers with Icons & Status
            item {
                state.todayTimes?.let { times ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.todayPrayersDetailTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val prayers = listOf(
                                Triple(PrayerType.FAJR, times.fajr, Icons.Rounded.NightsStay),
                                Triple(PrayerType.SUNRISE, times.sunrise, Icons.Rounded.WbTwilight),
                                Triple(PrayerType.DHUHR, times.dhuhr, Icons.Rounded.WbSunny),
                                Triple(PrayerType.ASR, times.asr, Icons.Rounded.WbCloudy),
                                Triple(PrayerType.MAGHRIB, times.maghrib, Icons.Rounded.WbTwilight),
                                Triple(PrayerType.ISHA, times.isha, Icons.Rounded.NightsStay)
                            )

                            prayers.forEach { (type, time, icon) ->
                                val isNext = state.nextPrayerInfo?.nextPrayer == type
                                val isCurrent = state.nextPrayerInfo?.currentPrayer == type

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            when {
                                                isNext -> extended.goldAccent.copy(alpha = 0.18f)
                                                isCurrent -> SihamPalette.PrimaryEmerald.copy(alpha = 0.12f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isNext) extended.goldAccent else SihamPalette.PrimaryEmerald,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = strings.prayerName(type),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isNext || isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isNext) {
                                            Surface(
                                                color = extended.goldAccent,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = strings.nextPrayerBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Black,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = formatTime12h(time, strings.isEnglish),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isNext) extended.goldAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Prayer Notifications Quick Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = extended.goldAccent
                                )
                                Column {
                                    Text(
                                        text = strings.prayerAlertsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.prayerAlertsSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = state.prayerPreferences.notificationsEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !hasNotificationPermission &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.setNotificationsEnabled(checked)
                                },
                                modifier = Modifier.testTag("prayer_notifications_master_switch")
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
                                        text = strings.prayerAlertsPermissionNotice,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.allowShortButton)
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrayerType.dailyObligatoryPrayers.forEach { prayer ->
                                val selected = state.prayerPreferences.isPrayerToggleActive(prayer)
                                FilterChip(
                                    selected = selected,
                                    enabled = state.prayerPreferences.notificationsEnabled,
                                    onClick = {
                                        viewModel.setPrayerNotificationEnabled(prayer, !selected)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("prayer_notify_chip_${prayer.name.lowercase()}"),
                                    label = { Text(strings.prayerName(prayer)) }
                                )
                            }
                        }
                    }
                }
            }

            // Exact alarm permission status
            item {
                ExactAlarmCard(
                    canScheduleExact = state.canScheduleExactAlarms,
                    onOpenSettings = {
                        val intent = ExactAlarmPermission.settingsIntent(context)
                        if (intent != null) {
                            runCatching { exactAlarmLauncher.launch(intent) }
                        }
                    },
                    isEnglish = strings.isEnglish
                )
            }

            // Adhan sound selection
            item {
                AdhanSoundCard(
                    selected = AdhanSound.fromId(state.prayerPreferences.adhanSoundId),
                    onSelect = viewModel::setAdhanSound,
                    onPreview = viewModel::previewAdhan,
                    isEnglish = strings.isEnglish,
                    customName = state.prayerPreferences.customAdhanDisplayName,
                    onPickCustom = {
                        runCatching { customAdhanLauncher.launch(arrayOf("audio/*")) }
                    },
                    onClearCustom = viewModel::clearCustomAdhan,
                    message = state.adhanMessage
                )
            }

            // Manual per-prayer offsets
            item {
                PrayerOffsetsCard(
                    offsets = state.prayerPreferences.offsets,
                    labelFor = { prayer -> strings.prayerName(prayer) },
                    onOffsetChange = viewModel::setPrayerOffset,
                    onReset = viewModel::resetPrayerOffsets,
                    isEnglish = strings.isEnglish
                )
            }

            // Calculation info and methodology banner
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${strings.calcMethodBannerPrefix}: ${strings.calculationMethodLabel(state.calculationMethod)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${strings.asrMethodBannerPrefix}: ${strings.asrMethodLabel(state.asrMethod)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val hijriOffsetDisplay = if (state.hijriOffset == 0) {
                            strings.hijriOffsetNone
                        } else {
                            strings.hijriOffsetDays(state.hijriOffset)
                        }
                        Text(
                            text = "${strings.hijriOffsetBannerPrefix}: $hijriOffsetDisplay",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Button to Qibla Compass
            item {
                Button(
                    onClick = onOpenQibla,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_qibla_compass_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Explore, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.openQiblaCompassButton,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Modal Sheet for Selecting City with Arabic search bar
    if (showCitySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var citySearchQuery by remember { mutableStateOf("") }
        val normalizedQuery = remember(citySearchQuery) {
            ArabicTextNormalizer.normalize(citySearchQuery.trim())
        }
        val filteredCities = remember(state.allCities, normalizedQuery) {
            if (normalizedQuery.isBlank()) {
                state.allCities
            } else {
                state.allCities.filter { city ->
                    ArabicTextNormalizer.normalize(city.arabicName).contains(normalizedQuery) ||
                        ArabicTextNormalizer.normalize(city.country).contains(normalizedQuery) ||
                        city.id.contains(citySearchQuery.trim(), ignoreCase = true)
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.chooseCitySheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = citySearchQuery,
                    onValueChange = { citySearchQuery = it },
                    placeholder = { Text(strings.citySearchPlaceholder) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (citySearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { citySearchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = strings.clearContentDesc)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_field")
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                ) {
                    if (filteredCities.isEmpty()) {
                        item {
                            Text(
                                text = strings.noMatchingCityMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(filteredCities, key = { it.id }) { city ->
                            val isSelected = city.id == state.currentCity.id && !state.isGpsActive

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) SihamPalette.PrimaryEmerald.copy(alpha = 0.15f) else Color.Transparent)
                                    .clickable {
                                        viewModel.selectCity(city.id)
                                        showCitySheet = false
                                    }
                                    .padding(12.dp)
                                    .testTag("city_item_${city.id}"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = city.arabicName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    Text(
                                        text = city.country,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = SihamPalette.PrimaryEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Settings Dialog for Calculation Method, Madhhab, Hijri Offset & Notifications
    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = {
                Text(
                    text = strings.prayerSettingsContentDesc,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.calcMethodDialogLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    CalculationMethod.entries.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setCalculationMethod(method) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.calculationMethod == method) Icons.Rounded.Check else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = if (state.calculationMethod == method) SihamPalette.PrimaryEmerald else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.calculationMethodLabel(method),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (state.calculationMethod == method) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text(
                        text = strings.asrMethodDialogLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    AsrJuristicMethod.entries.forEach { asr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setAsrMethod(asr) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.asrMethod == asr) Icons.Rounded.Check else Icons.Rounded.WbCloudy,
                                contentDescription = null,
                                tint = if (state.asrMethod == asr) SihamPalette.PrimaryEmerald else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.asrMethodLabel(asr),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (state.asrMethod == asr) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                    Text(
                        text = strings.hijriOffsetDialogLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(-2, -1, 0, 1, 2).forEach { offset ->
                            FilterChip(
                                selected = state.hijriOffset == offset,
                                onClick = { viewModel.setHijriOffset(offset) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(if (offset == 0) "0" else (if (offset > 0) "+$offset" else "$offset")) }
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
                        Text(
                            text = strings.adhanAlertsSwitchLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Switch(
                            checked = state.prayerPreferences.notificationsEnabled,
                            onCheckedChange = { checked ->
                                if (checked && !hasNotificationPermission &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setNotificationsEnabled(checked)
                            },
                            modifier = Modifier.testTag("prayer_dialog_notifications_switch")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showSettingsDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.doneButton)
                }
            }
        )
    }
}
