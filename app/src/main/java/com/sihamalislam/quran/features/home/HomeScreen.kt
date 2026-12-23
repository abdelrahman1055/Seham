package com.sihamalislam.quran.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ExposurePlus1
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.core.domain.model.MemorizationSummary
import com.sihamalislam.quran.core.domain.model.QuranDatasetMeta
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.RecentReadingPosition
import com.sihamalislam.quran.features.prayer.domain.model.NextPrayerInfo
import com.sihamalislam.quran.features.prayer.domain.model.PrayerAlertMode
import com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    prayerViewModel: com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel? = null,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenSurahs: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemorization: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenPrayerTimes: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenAdhkar: () -> Unit = {},
    onOpenTasbeeh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("integrity_loading_box"),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "جارٍ التحقق من سلامة النص العثماني وبصمة SHA-256...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        is QuranIntegrityState.Failed -> {
            QuranIntegrityHaltedScreen(
                failure = integrity.failure,
                onRetry = viewModel::retryIntegrityCheck,
                modifier = modifier
            )
        }

        is QuranIntegrityState.Verified -> {
            HomeSuccessContent(
                state = state,
                meta = integrity.meta,
                prayerViewModel = prayerViewModel,
                onOpenReader = onOpenReader,
                onOpenSurahs = onOpenSurahs,
                onOpenSearch = onOpenSearch,
                onOpenAudio = onOpenAudio,
                onOpenMemorization = onOpenMemorization,
                onOpenSettings = onOpenSettings,
                onOpenPrayerTimes = onOpenPrayerTimes,
                onOpenQibla = onOpenQibla,
                onOpenAdhkar = onOpenAdhkar,
                onOpenTasbeeh = onOpenTasbeeh,
                onIncrementWird = viewModel::incrementDailyWirdPage,
                onCycleTheme = viewModel::cycleThemeMode,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSuccessContent(
    state: HomeUiState,
    meta: QuranDatasetMeta,
    prayerViewModel: com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel? = null,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenSurahs: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemorization: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrayerTimes: () -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenAdhkar: () -> Unit = {},
    onOpenTasbeeh: () -> Unit = {},
    onIncrementWird: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showIntegrityDialog by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val prayerUiState = prayerViewModel?.uiState?.collectAsStateWithLifecycle()?.value
    val recentThree = remember(state.preferences.recentPositions) {
        state.preferences.recentPositions.take(3)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (extended.isDarkSurface) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (extended.isDarkSurface) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        SihamPalette.AccentGold
                                    }
                                )
                        )
                        AssistChip(
                            onClick = { showIntegrityDialog = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("integrity_badge_chip"),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "حالة سلامة المصحف",
                                    modifier = Modifier.size(18.dp),
                                    tint = if (extended.isDarkSurface) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            },
                            label = {
                                Text(
                                    text = "${meta.ayahCount} آية",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onCycleTheme,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (state.preferences.themeMode == ReadingThemeMode.LIGHT) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = "تبديل المظهر",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settingsContentDesc,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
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
                    .testTag("home_lazy_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "home_prayer_hero") {
                    HomeCreamHeroCard(
                        nextPrayerInfo = prayerUiState?.nextPrayerInfo,
                        todayTimes = prayerUiState?.todayTimes,
                        cityName = prayerUiState?.currentCity?.arabicName ?: "القاهرة",
                        onOpenPrayerTimes = onOpenPrayerTimes
                    )
                }

                item(key = "home_prayer_strip") {
                    HomePrayerStrip(
                        times = prayerUiState?.todayTimes,
                        nextPrayer = prayerUiState?.nextPrayerInfo?.nextPrayer,
                        alertModeFor = { prayer ->
                            prayerUiState?.prayerPreferences?.alertModeFor(prayer)
                                ?: PrayerAlertMode.ADHAN
                        },
                        onSelectAlertMode = { prayer, mode ->
                            prayerViewModel?.setPrayerAlertMode(prayer, mode)
                        }
                    )
                }

                item(key = "home_date_line") {
                    HomeDateLine(times = prayerUiState?.todayTimes)
                }

                item(key = "home_quick_access") {
                    HomeQuickAccessSection(
                        surahCount = state.surahs.size,
                        city = prayerUiState?.currentCity,
                        onOpenQuran = onOpenSurahs,
                        onOpenAdhkar = onOpenAdhkar,
                        onOpenPrayerTimes = onOpenPrayerTimes,
                        onOpenQibla = onOpenQibla,
                        onOpenTasbeeh = onOpenTasbeeh,
                        onOpenSources = { showIntegrityDialog = true }
                    )
                }

                item(key = "home_search_row") {
                    HomeSearchAndAudioRow(
                        onOpenSearch = onOpenSearch,
                        onOpenAudio = onOpenAudio
                    )
                }

                if (state.preferences.hasSavedPosition) {
                    item(key = "continue_reading_card") {
                        HomeContinueReadingButton(
                            surahName = state.lastSurahName,
                            ayahNumber = state.preferences.position.ayahNumber,
                            onClick = {
                                onOpenReader(
                                    state.preferences.position.surahNumber,
                                    state.preferences.position.ayahNumber
                                )
                            }
                        )
                    }
                }

                item(key = "home_memorization_card") {
                    MemorizationSummaryCard(
                        summary = state.memorizationSummary,
                        onClick = onOpenMemorization
                    )
                }

                item(key = "home_wird_card") {
                    DailyWirdCard(
                        completed = state.preferences.dailyWirdCompletedPages,
                        target = state.preferences.dailyWirdTargetPages,
                        percent = state.wirdPercentage,
                        loggedDaysCount = state.preferences.wirdHistory.size,
                        lastLoggedDayCompleted = state.preferences.wirdHistory.firstOrNull()?.completedPages,
                        onIncrement = onIncrementWird
                    )
                }

                if (recentThree.isNotEmpty()) {
                    item(key = "recent_three_surahs") {
                        LastThreeSurahsCard(
                            recent = recentThree,
                            surahNameLookup = { surahNum ->
                                state.surahs.firstOrNull { it.number == surahNum }?.nameArabic
                                    ?: surahNum.toString()
                            },
                            onOpenReader = onOpenReader
                        )
                    }
                }

            }
        }
    }

    if (showIntegrityDialog) {
        AlertDialog(
            onDismissRequest = { showIntegrityDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("توثيق سلامة بيانات القرآن", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المصدر: ${meta.sourceName}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "نظام الترقيم: ${meta.numberingSystem}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "عدد السور: ${meta.surahCount} • الآيات: ${meta.ayahCount}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "إصدار القاعدة: ${meta.databaseVersion}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "بصمة SHA-256 (النص العثماني):\n${meta.sha256Uthmani}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showIntegrityDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun LastThreeSurahsCard(
    recent: List<RecentReadingPosition>,
    surahNameLookup: (Int) -> String,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_recent_3_surahs"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.lastThreeSurahsTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recent.forEach { item ->
                    val name = surahNameLookup(item.surahNumber)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenReader(item.surahNumber, item.ayahNumber) }
                            .testTag("home_recent_surah_${item.surahNumber}"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "سورة $name",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "آية ${item.ayahNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyWirdCard(
    completed: Int,
    target: Int,
    percent: Int,
    loggedDaysCount: Int,
    lastLoggedDayCompleted: Int?,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.dailyWird,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (extended.isDarkSurface) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { percent / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$completed / $target صفحات",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (loggedDaysCount > 0 && lastLoggedDayCompleted != null) {
                        Text(
                            text = "أيام مسجلة سابقة: $loggedDaysCount (آخرها $lastLoggedDayCompleted ص)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("wird_history_summary_text")
                        )
                    }
                }
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("increment_wird_button")
                ) {
                    Icon(
                        imageVector = if (completed >= target) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                        contentDescription = "تسجيل قراءة صفحة من الورد",
                        tint = if (extended.isDarkSurface) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun MemorizationSummaryCard(
    summary: MemorizationSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_memorization_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.memorizationProgress,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Rounded.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = strings.memorizedAyahsLabel(summary.memorizedAyahsCount),
                style = MaterialTheme.typography.titleLarge,
                color = if (extended.isDarkSurface) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home_memorized_ayahs_text")
            )
            Text(
                text = strings.dueTodayLabel(summary.dueForReviewAyahsCount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (summary.dueForReviewAyahsCount > 0) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("home_due_ayahs_text")
            )
        }
    }
}
