package com.sihamalislam.quran.features.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.SurahsIndexSkeleton
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.util.LoadMoreRow
import com.sihamalislam.quran.core.design.util.rememberPagedWindow
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.JuzInfo
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.RecentReadingPosition
import com.sihamalislam.quran.core.domain.model.Surah
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahsScreen(
    viewModel: HomeViewModel,
    onNavigateBack: () -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            SurahsIndexSkeleton(
                modifier = modifier.testTag("surahs_loading_skeleton")
            )
        }
        is QuranIntegrityState.Failed -> {
            QuranIntegrityHaltedScreen(
                failure = integrity.failure,
                onRetry = viewModel::retryIntegrityCheck,
                modifier = modifier
            )
        }
        is QuranIntegrityState.Verified -> {
            SurahsScreenContent(
                state = state,
                onNavigateBack = onNavigateBack,
                onOpenReader = onOpenReader,
                onSelectTab = viewModel::selectTab,
                onFilterChange = viewModel::updateQuickFilter,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SurahsScreenContent(
    state: HomeUiState,
    onNavigateBack: () -> Unit,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onSelectTab: (HomeIndexTab) -> Unit,
    onFilterChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val listState = rememberLazyListState()
    // The surah window lives outside the lazy list: a LazyListScope block is not a composable
    // context, so the paging state has to be created here and only read below.
    val surahWindow = rememberPagedWindow(
        totalCount = if (state.selectedTab == HomeIndexTab.SURAHS) {
            state.filteredSurahs.size
        } else {
            0
        },
        listState = listState
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("surahs_screen"),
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
                            .testTag("surahs_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.tabSurahs,
                        style = MaterialTheme.typography.titleLarge
                    )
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
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Up to 5 separate recent reading positions ("آخر ما قرأت")
                if (state.preferences.recentPositions.isNotEmpty()) {
                    item(key = "recent_five_positions") {
                        RecentPositionsCard(
                            recent = state.preferences.recentPositions,
                            surahNameLookup = { surahNum ->
                                state.surahs.firstOrNull { it.number == surahNum }?.nameArabic
                                    ?: surahNum.toString()
                            },
                            onOpenReader = onOpenReader
                        )
                    }
                }

                item(key = "surahs_index_tabs") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabRow(
                            selectedTabIndex = state.selectedTab.ordinal,
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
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
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_tab_${tab.name.lowercase()}"),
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
                                shape = RoundedCornerShape(16.dp),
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
                                items = state.filteredSurahs.take(surahWindow.visibleCount),
                                key = { "surah_${it.number}" }
                            ) { surah ->
                                SurahIndexCard(
                                    surah = surah,
                                    goldColor = extended.goldAccent,
                                    isDark = extended.isDarkSurface,
                                    onClick = { onOpenReader(surah.number, 1) }
                                )
                            }
                            if (surahWindow.hasMore) {
                                item(key = "surahs_load_more") {
                                    LoadMoreRow(
                                        hasMore = true,
                                        onLoadMore = { surahWindow.loadMore() }
                                    )
                                }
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
                                isDark = extended.isDarkSurface,
                                onClick = { onOpenReader(juz.startSurah, juz.startAyah) }
                            )
                        }
                    }

                    HomeIndexTab.BOOKMARKS -> {
                        if (state.bookmarks.isEmpty()) {
                            item {
                                EmptyIndexMessage(message = strings.emptyBookmarksMsg)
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
}

@Composable
private fun RecentPositionsCard(
    recent: List<RecentReadingPosition>,
    surahNameLookup: (Int) -> String,
    onOpenReader: (surahNumber: Int, ayahNumber: Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recent_reading_list_card"),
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
                    text = strings.recentPositionsTitle,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            recent.forEach { entry ->
                val surahName = surahNameLookup(entry.surahNumber)
                val formattedTime = remember(entry.updatedAtMillis) {
                    timeFormatter.format(Date(entry.updatedAtMillis))
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenReader(entry.surahNumber, entry.ayahNumber) }
                        .testTag("recent_position_item_${entry.surahNumber}_${entry.ayahNumber}"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سورة $surahName • الآية ${entry.ayahNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (extended.isDarkSurface) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahIndexCard(
    surah: Surah,
    goldColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("surah_card_${surah.number}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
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
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${surah.revelationType.arabicLabel} • ${surah.ayahCount} آية • صفحة ${surah.startPage}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "ج ${surah.startJuz}",
                style = MaterialTheme.typography.labelLarge,
                color = if (isDark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun JuzIndexCard(
    juz: JuzInfo,
    goldColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("juz_card_${juz.juzNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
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
                        text = "الجزء ${juz.juzNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "يبدأ من سورة ${juz.startSurahName} • آية ${juz.startAyah}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "صفحة ${juz.startPage}",
                style = MaterialTheme.typography.labelLarge,
                color = if (isDark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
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
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("bookmark_card_${bookmark.surahNumber}_${bookmark.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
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
                    text = "الآية ${bookmark.ayahNumber}",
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
