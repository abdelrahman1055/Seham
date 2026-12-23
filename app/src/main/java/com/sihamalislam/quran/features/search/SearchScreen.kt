package com.sihamalislam.quran.features.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.SearchResultsSkeleton
import com.sihamalislam.quran.core.design.components.formatAyahMarker
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.design.util.LoadMoreRow
import com.sihamalislam.quran.core.design.util.rememberPagedWindow
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.QuranSearchResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNavigateBack: () -> Unit,
    onOpenResultInReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            SearchResultsSkeleton(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = 16.dp)
                    .testTag("search_loading_skeleton")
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
            SearchScreenContent(
                state = state,
                onNavigateBack = onNavigateBack,
                onQueryChange = viewModel::updateQuery,
                onSelectSurahFilter = viewModel::selectSurahFilter,
                onSelectJuzFilter = viewModel::selectJuzFilter,
                onClearFilters = viewModel::clearFilters,
                onOpenResultInReader = onOpenResultInReader,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchScreenContent(
    state: SearchUiState,
    onNavigateBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectSurahFilter: (Int?) -> Unit,
    onSelectJuzFilter: (Int?) -> Unit,
    onClearFilters: () -> Unit,
    onOpenResultInReader: (surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSurahFilterSheet by remember { mutableStateOf(false) }
    var showJuzFilterSheet by remember { mutableStateOf(false) }
    val resultsListState = rememberLazyListState()
    val selectedSurahName = remember(state.selectedSurahNumber, state.surahs) {
        state.surahs.firstOrNull { it.number == state.selectedSurahNumber }?.nameArabic
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("search_screen"),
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
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                },
                title = {
                    Text(
                        text = "البحث في القرآن الكريم",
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_input"),
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "بحث"
                        )
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = "مسح البحث"
                                )
                            }
                        }
                    },
                    placeholder = {
                        Text("ابحث بكلمة أو جملة أو جزء من كلمة...")
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.selectedSurahNumber != null,
                        onClick = { showSurahFilterSheet = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_surah_chip"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.FilterAlt,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text(
                                selectedSurahName?.let { "السورة: $it" } ?: "تصفية بالسورة"
                            )
                        }
                    )

                    FilterChip(
                        selected = state.selectedJuzNumber != null,
                        onClick = { showJuzFilterSheet = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_juz_chip"),
                        label = {
                            Text(
                                state.selectedJuzNumber?.let { "الجزء $it" }
                                    ?: "تصفية بالجزء"
                            )
                        }
                    )

                    if (state.selectedSurahNumber != null || state.selectedJuzNumber != null) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("clear_filters_button")
                        ) {
                            Text("إلغاء التصفية")
                        }
                    }
                }

                when (val resultState = state.resultState) {
                    is SearchResultState.Idle -> {
                        SearchIdleSuggestions(
                            onSuggestionClick = onQueryChange
                        )
                    }

                    is SearchResultState.Loading -> {
                        SearchResultsSkeleton(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("search_results_loading_skeleton"),
                            showHeader = false
                        )
                    }

                    is SearchResultState.Empty -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("search_empty_state"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SearchOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.height(48.dp)
                                )
                                Text(
                                    text = "مفيش نتائج مطابقة لـ \"${resultState.query}\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is SearchResultState.Success -> {
                        val extended = LocalSihamExtendedColors.current
                        val accentColor = if (extended.isDarkSurface) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val resultsWindow = rememberPagedWindow(
                            totalCount = resultState.results.size,
                            listState = resultsListState
                        )
                        Text(
                            text = "عدد النتائج: ${resultState.results.size} (مرتبة حسب المصحف)",
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor,
                            modifier = Modifier.testTag("search_result_count")
                        )

                        LazyColumn(
                            state = resultsListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = resultState.results.take(resultsWindow.visibleCount),
                                key = { it.ayah.globalIndex }
                            ) { item ->
                                SearchResultCard(
                                    item = item,
                                    onClick = {
                                        onOpenResultInReader(
                                            item.ayah.surahNumber,
                                            item.ayah.ayahNumber
                                        )
                                    }
                                )
                            }
                            if (resultsWindow.hasMore) {
                                item(key = "search_load_more") {
                                    LoadMoreRow(
                                        hasMore = true,
                                        onLoadMore = { resultsWindow.loadMore() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showSurahFilterSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر السورة للتصفية", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        onSelectSurahFilter(null)
                        showSurahFilterSheet = false
                    }) {
                        Text("كل السور")
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.surahs, key = { it.number }) { surah ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectSurahFilter(surah.number)
                                    showSurahFilterSheet = false
                                },
                            color = if (state.selectedSurahNumber == surah.number) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RubElHizbBadge(number = surah.number, size = 32.dp)
                                    Text("سورة ${surah.nameArabic}", style = MaterialTheme.typography.titleMedium)
                                }
                                Text("${surah.ayahCount} آية", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJuzFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showJuzFilterSheet = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر الجزء للتصفية", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        onSelectJuzFilter(null)
                        showJuzFilterSheet = false
                    }) {
                        Text("كل الأجزاء")
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.juzs, key = { it.juzNumber }) { juz ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectJuzFilter(juz.juzNumber)
                                    showJuzFilterSheet = false
                                },
                            color = if (state.selectedJuzNumber == juz.juzNumber) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("الجزء ${juz.juzNumber}", style = MaterialTheme.typography.titleMedium)
                                Text("من سورة ${juz.startSurahName}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchIdleSuggestions(
    onSuggestionClick: (String) -> Unit
) {
    val suggestions = listOf("الرحمن", "الرحمان", "الصبر", "الحمد لله", "رب العالمين")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "بحث أوفلاين فوري على كل آيات القرآن الكريم مع تطبيع الهمزات والألف وتجاهل التشكيل وعلامات الوقف.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("أمثلة سريعة:", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEach { sample ->
                AssistChip(
                    onClick = { onSuggestionClick(sample) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(sample) }
                )
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    item: QuranSearchResult,
    onClick: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val accentColor = if (extended.isDarkSurface) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("search_result_${item.ayah.surahNumber}_${item.ayah.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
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
                    text = "سورة ${item.surahNameArabic} • الآية ${item.ayah.ayahNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
                Text(
                    text = "الجزء ${item.ayah.juz} • صفحة ${item.ayah.page}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.ayah.textUthmani + formatAyahMarker(item.ayah.ayahNumber),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
                    color = extended.readingInk
                )
            )
        }
    }
}
