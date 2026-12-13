package com.sihamalislam.quran.features.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GraphicEq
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.toArabicDigits
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.AmiriFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.theme.SihamPalette
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.JuzInfo
import com.sihamalislam.quran.core.domain.model.MemorizationSummary
import com.sihamalislam.quran.core.domain.model.QuranDatasetMeta
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.Surah

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemorization: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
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
                onRetry = viewModel::verifyQuranDataset,
                modifier = modifier
            )
        }

        is QuranIntegrityState.Verified -> {
            HomeSuccessContent(
                state = state,
                meta = integrity.meta,
                onOpenReader = onOpenReader,
                onOpenSearch = onOpenSearch,
                onOpenAudio = onOpenAudio,
                onOpenMemorization = onOpenMemorization,
                onOpenSettings = onOpenSettings,
                onSelectTab = viewModel::selectTab,
                onFilterChange = viewModel::updateQuickFilter,
                onIncrementWird = viewModel::incrementDailyWirdPage,
                onCycleTheme = viewModel::cycleThemeMode,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HomeSuccessContent(
    state: HomeUiState,
    meta: QuranDatasetMeta,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenMemorization: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (HomeIndexTab) -> Unit,
    onFilterChange: (String) -> Unit,
    onIncrementWird: () -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showIntegrityDialog by remember { mutableStateOf(false) }
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HomeTopHeader(
                        themeMode = state.preferences.themeMode,
                        meta = meta,
                        onCycleTheme = onCycleTheme,
                        onOpenSettings = onOpenSettings,
                        onShowIntegrityDetails = { showIntegrityDialog = true }
                    )
                }

                item {
                    ContinueReadingHeroCard(
                        surahName = state.lastSurahName,
                        surahNumber = state.preferences.position.surahNumber,
                        ayahNumber = state.preferences.position.ayahNumber,
                        onContinueClick = {
                            onOpenReader(
                                state.preferences.position.surahNumber,
                                state.preferences.position.ayahNumber
                            )
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("home_open_search_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(strings.searchQuran)
                        }
                        FilledTonalButton(
                            onClick = onOpenAudio,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("home_open_audio_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text(strings.audioRecitations)
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DailyWirdCard(
                            completed = state.preferences.dailyWirdCompletedPages,
                            target = state.preferences.dailyWirdTargetPages,
                            percent = state.wirdPercentage,
                            onIncrement = onIncrementWird,
                            modifier = Modifier.weight(1f)
                        )
                        MemorizationSummaryCard(
                            summary = state.memorizationSummary,
                            onClick = onOpenMemorization,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabRow(
                            selectedTabIndex = state.selectedTab.ordinal,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            HomeIndexTab.entries.forEach { tab ->
                                val title = when (tab) {
                                    HomeIndexTab.SURAHS -> strings.tabSurahs
                                    HomeIndexTab.JUZS -> strings.tabJuzs
                                    HomeIndexTab.BOOKMARKS -> strings.tabBookmarks
                                }
                                Tab(
                                    selected = state.selectedTab == tab,
                                    onClick = { onSelectTab(tab) },
                                    modifier = Modifier.testTag("home_tab_${tab.name.lowercase()}"),
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                )
                            }
                        }

                        if (state.selectedTab == HomeIndexTab.SURAHS) {
                            OutlinedTextField(
                                value = state.quickFilterQuery,
                                onValueChange = onFilterChange,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("surah_quick_filter_input"),
                                shape = RoundedCornerShape(14.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = strings.quickFilterPlaceholder
                                    )
                                },
                                placeholder = {
                                    Text(strings.quickFilterPlaceholder)
                                }
                            )
                        }
                    }
                }

                when (state.selectedTab) {
                    HomeIndexTab.SURAHS -> {
                        if (state.filteredSurahs.isEmpty()) {
                            item {
                                EmptyIndexMessage(message = strings.emptyFilterMsg)
                            }
                        } else {
                            items(
                                items = state.filteredSurahs,
                                key = { "surah_${it.number}" }
                            ) { surah ->
                                SurahIndexCard(
                                    surah = surah,
                                    goldColor = extended.goldAccent,
                                    onClick = { onOpenReader(surah.number, 1) }
                                )
                            }
                        }
                    }

                    HomeIndexTab.JUZS -> {
                        items(
                            items = state.juzIndex,
                            key = { "juz_${it.juzNumber}" }
                        ) { juz ->
                            JuzIndexCard(
                                juz = juz,
                                goldColor = extended.goldAccent,
                                onClick = { onOpenReader(juz.startSurah, juz.startAyah) }
                            )
                        }
                    }

                    HomeIndexTab.BOOKMARKS -> {
                        if (state.bookmarks.isEmpty()) {
                            item {
                                EmptyIndexMessage(
                                    message = strings.emptyBookmarksMsg
                                )
                            }
                        } else {
                            items(
                                items = state.bookmarks,
                                key = { "bookmark_${it.surahNumber}_${it.ayahNumber}" }
                            ) { bookmark ->
                                BookmarkIndexCard(
                                    bookmark = bookmark,
                                    onClick = {
                                        onOpenReader(bookmark.surahNumber, bookmark.ayahNumber)
                                    }
                                )
                            }
                        }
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
                        "عدد السور: ${meta.surahCount.toArabicDigits()} • الآيات: ${meta.ayahCount.toArabicDigits()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "إصدار القاعدة: ${meta.databaseVersion.toArabicDigits()}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "بصمة SHA-256 (النص العثماني):\n${meta.sha256Uthmani}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntegrityDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun HomeTopHeader(
    themeMode: ReadingThemeMode,
    meta: QuranDatasetMeta,
    onCycleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowIntegrityDetails: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = strings.appTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            AssistChip(
                onClick = onShowIntegrityDetails,
                modifier = Modifier.testTag("integrity_badge_chip"),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "حالة سلامة المصحف",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = {
                    Text(
                        text = "${strings.verifiedBadgePrefix} • ${meta.ayahCount.toArabicDigits()} ${strings.ayahUnit}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.settingsContentDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("home_theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (themeMode == ReadingThemeMode.LIGHT) {
                            Icons.Rounded.LightMode
                        } else {
                            Icons.Rounded.DarkMode
                        },
                        contentDescription = "تبديل المظهر (${themeMode.arabicLabel})",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingHeroCard(
    surahName: String,
    surahNumber: Int,
    ayahNumber: Int,
    onContinueClick: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .testTag("continue_reading_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.55f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            SihamPalette.Emerald900,
                            SihamPalette.Emerald700
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.lastReadingLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = SihamPalette.Gold200
                        )
                        Text(
                            text = "${strings.surahWord} $surahName",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 30.sp
                            ),
                            color = SihamPalette.Ivory50
                        )
                        Text(
                            text = "${strings.surahWord} ${surahNumber.toArabicDigits()} • ${strings.ayahWord} ${ayahNumber.toArabicDigits()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SihamPalette.Emerald100
                        )
                    }
                    RubElHizbBadge(
                        number = surahNumber,
                        size = 54.dp,
                        borderColor = SihamPalette.Gold400,
                        fillColor = SihamPalette.Emerald800,
                        textColor = SihamPalette.Gold200
                    )
                }

                Button(
                    onClick = onContinueClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("continue_reading_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SihamPalette.Gold500,
                        contentColor = SihamPalette.Emerald900
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = strings.continueReading,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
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
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    text = "${percent.toArabicDigits()}٪",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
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
                Text(
                    text = "${completed.toArabicDigits()} / ${target.toArabicDigits()} صفحات",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("increment_wird_button")
                ) {
                    Icon(
                        imageVector = if (completed >= target) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                        contentDescription = "تسجيل قراءة صفحة من الورد",
                        tint = MaterialTheme.colorScheme.primary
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
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_memorization_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = strings.memorizedAyahsLabel(summary.memorizedAyahsCount),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home_memorized_ayahs_text")
            )
            Text(
                text = strings.dueTodayLabel(summary.dueForReviewAyahsCount),
                style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun SurahIndexCard(
    surah: Surah,
    goldColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("surah_card_${surah.number}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RubElHizbBadge(
                    number = surah.number,
                    size = 42.dp,
                    borderColor = goldColor
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "سورة ${surah.nameArabic}",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            fontSize = 21.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${surah.revelationType.arabicLabel} • ${surah.ayahCount.toArabicDigits()} آية • صفحة ${surah.startPage.toArabicDigits()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "ج ${surah.startJuz.toArabicDigits()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun JuzIndexCard(
    juz: JuzInfo,
    goldColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("juz_card_${juz.juzNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RubElHizbBadge(
                    number = juz.juzNumber,
                    size = 42.dp,
                    borderColor = goldColor
                )
                Column {
                    Text(
                        text = "الجزء ${juz.juzNumber.toArabicDigits()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يبدأ من سورة ${juz.startSurahName} • آية ${juz.startAyah.toArabicDigits()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "صفحة ${juz.startPage.toArabicDigits()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BookmarkIndexCard(
    bookmark: Bookmark,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("bookmark_card_${bookmark.surahNumber}_${bookmark.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Column {
                Text(
                    text = "سورة ${bookmark.surahNameArabic}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "الآية ${bookmark.ayahNumber.toArabicDigits()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyIndexMessage(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
