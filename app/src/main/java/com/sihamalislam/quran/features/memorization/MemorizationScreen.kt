package com.sihamalislam.quran.features.memorization

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.formatAyahMarker
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.AyahHideLevel
import com.sihamalislam.quran.core.domain.model.MemorizationSegment
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.memorization.domain.AyahHidingFormatter
import com.sihamalislam.quran.features.memorization.domain.SpacedRepetitionScheduler

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemorizationScreen(
    viewModel: MemorizationViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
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
            MemorizationContent(
                state = state,
                onNavigateBack = {
                    viewModel.stopTalqeen()
                    onNavigateBack()
                },
                onSelectTab = viewModel::selectTab,
                onSelectSurah = viewModel::selectSurah,
                onUpdateRange = viewModel::updateAyahRange,
                onSelectRepetition = viewModel::selectRepetitionCount,
                onCreateAndStart = viewModel::createSegmentAndOpenTalqeen,
                onSelectHideLevel = viewModel::setHideLevel,
                onTogglePeek = viewModel::togglePeekAyah,
                onStartTalqeen = viewModel::startTalqeenForCurrentSelection,
                onStopTalqeen = viewModel::stopTalqeen,
                onAdvanceTalqeen = viewModel::advanceTalqeenStep,
                onMarkMemorized = viewModel::markActiveSegmentMemorized,
                onOpenSegment = viewModel::openSegmentInPractice,
                onSubmitReview = viewModel::submitReview,
                onDeleteSegment = viewModel::deleteSegment,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemorizationContent(
    state: MemorizationUiState,
    onNavigateBack: () -> Unit,
    onSelectTab: (MemorizationTab) -> Unit,
    onSelectSurah: (Surah) -> Unit,
    onUpdateRange: (Int, Int) -> Unit,
    onSelectRepetition: (Int) -> Unit,
    onCreateAndStart: (Boolean) -> Unit,
    onSelectHideLevel: (AyahHideLevel) -> Unit,
    onTogglePeek: (Int) -> Unit,
    onStartTalqeen: () -> Unit,
    onStopTalqeen: () -> Unit,
    onAdvanceTalqeen: () -> Unit,
    onMarkMemorized: () -> Unit,
    onOpenSegment: (MemorizationSegment, Boolean) -> Unit,
    onSubmitReview: (Long, Boolean) -> Unit,
    onDeleteSegment: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var showSurahPicker by remember { mutableStateOf(false) }
    val selectedSurah = state.surahs.firstOrNull { it.number == state.selectedSurahNumber }
    val listState = rememberLazyListState()

    LaunchedEffect(state.selectedTab) {
        listState.scrollToItem(0)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("memorization_screen"),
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
                            .testTag("memorization_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backContentDesc
                        )
                    }
                },
                title = {
                    Column {
                        Text(strings.memTitle, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = strings.memSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
            ) {
                TabRow(
                    selectedTabIndex = state.selectedTab.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = state.selectedTab == MemorizationTab.PLAN,
                        onClick = { onSelectTab(MemorizationTab.PLAN) },
                        modifier = Modifier.testTag("mem_tab_plan"),
                        text = { Text(strings.memTabPlan) }
                    )
                    Tab(
                        selected = state.selectedTab == MemorizationTab.PRACTICE,
                        onClick = { onSelectTab(MemorizationTab.PRACTICE) },
                        modifier = Modifier.testTag("mem_tab_practice"),
                        text = { Text(strings.memTabPractice) }
                    )
                    Tab(
                        selected = state.selectedTab == MemorizationTab.REVIEW,
                        onClick = { onSelectTab(MemorizationTab.REVIEW) },
                        modifier = Modifier.testTag("mem_tab_review"),
                        text = {
                            val badge = if (state.dueSegments.isNotEmpty()) {
                                " (${state.dueSegments.size})"
                            } else ""
                            Text(strings.memTabReview + badge)
                        }
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("memorization_lazy_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        MemorizationStatsBanner(state = state)
                    }

                    when (state.selectedTab) {
                        MemorizationTab.PLAN -> {
                            item {
                                SegmentBuilderCard(
                                    selectedSurah = selectedSurah,
                                    fromAyah = state.fromAyah,
                                    toAyah = state.toAyah,
                                    repetitionCount = state.repetitionCount,
                                    onOpenSurahPicker = { showSurahPicker = true },
                                    onUpdateRange = onUpdateRange,
                                    onSelectRepetition = onSelectRepetition,
                                    onStartTalqeen = { onCreateAndStart(true) },
                                    onSaveOnly = { onCreateAndStart(false) }
                                )
                            }
                            if (state.activeSegmentAyahs.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "${strings.surahWord} ${selectedSurah?.nameArabic ?: ""} (${state.fromAyah} - ${state.toAyah})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                items(
                                    items = state.activeSegmentAyahs,
                                    key = { "plan_ayah_${it.globalIndex}" }
                                ) { ayah ->
                                    PracticeAyahCard(
                                        ayah = ayah,
                                        hideLevel = AyahHideLevel.FULL,
                                        isPeeked = false,
                                        onTogglePeek = {}
                                    )
                                }
                            }
                        }

                        MemorizationTab.PRACTICE -> {
                            item {
                                TalqeenControlCard(
                                    state = state,
                                    surahName = selectedSurah?.nameArabic ?: "",
                                    onStart = onStartTalqeen,
                                    onStop = onStopTalqeen,
                                    onAdvance = onAdvanceTalqeen,
                                    onMarkMemorized = onMarkMemorized
                                )
                            }
                            item {
                                HideLevelSelectorCard(
                                    selectedLevel = state.hideLevel,
                                    onSelectLevel = onSelectHideLevel
                                )
                            }
                            items(
                                items = state.activeSegmentAyahs,
                                key = { "practice_ayah_${it.globalIndex}" }
                            ) { ayah ->
                                PracticeAyahCard(
                                    ayah = ayah,
                                    hideLevel = state.hideLevel,
                                    isPeeked = ayah.ayahNumber in state.peekedAyahNumbers,
                                    onTogglePeek = { onTogglePeek(ayah.ayahNumber) }
                                )
                            }
                        }

                        MemorizationTab.REVIEW -> {
                            if (state.reviewFeedbackMessage != null) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = state.reviewFeedbackMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                        )
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = strings.dueReviewsTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (state.dueSegments.isEmpty()) {
                                item {
                                    EmptyNoticeCard(text = strings.noDueReviewsNow)
                                }
                            } else {
                                items(
                                    items = state.dueSegments,
                                    key = { "due_${it.id}" }
                                ) { seg ->
                                    SegmentReviewCard(
                                        segment = seg,
                                        isDue = true,
                                        onPractice = { onOpenSegment(seg, true) },
                                        onCorrect = { onSubmitReview(seg.id, true) },
                                        onWrong = { onSubmitReview(seg.id, false) },
                                        onDelete = { onDeleteSegment(seg.id) }
                                    )
                                }
                            }

                            item {
                                Text(
                                    text = strings.allSegmentsTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (state.allSegments.isEmpty()) {
                                item {
                                    EmptyNoticeCard(text = strings.noSegmentsYet)
                                }
                            } else {
                                items(
                                    items = state.allSegments,
                                    key = { "seg_${it.id}" }
                                ) { seg ->
                                    val endOfToday = SpacedRepetitionScheduler.endOfTodayMillis()
                                    val isDue = seg.isMemorized && seg.nextReviewAtMillis <= endOfToday
                                    SegmentReviewCard(
                                        segment = seg,
                                        isDue = isDue,
                                        onPractice = { onOpenSegment(seg, false) },
                                        onCorrect = { onSubmitReview(seg.id, true) },
                                        onWrong = { onSubmitReview(seg.id, false) },
                                        onDelete = { onDeleteSegment(seg.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSurahPicker) {
        ModalBottomSheet(onDismissRequest = { showSurahPicker = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(strings.chooseSurah, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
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
                                    onSelectSurah(surah)
                                    showSurahPicker = false
                                }
                                .testTag("mem_surah_option_${surah.number}"),
                            color = if (surah.number == state.selectedSurahNumber) {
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
                                    Text(
                                        text = "${strings.surahWord} ${surah.nameArabic}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "${surah.ayahCount} ${strings.ayahUnit}",
                                    style = MaterialTheme.typography.labelMedium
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
private fun MemorizationStatsBanner(state: MemorizationUiState) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val accentColor = if (extended.isDarkSurface) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.memorizedAyahsLabel(state.summary.memorizedAyahsCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    modifier = Modifier.testTag("mem_banner_memorized_count")
                )
                Text(
                    text = strings.dueTodayLabel(state.summary.dueForReviewAyahsCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("mem_banner_due_count")
                )
            }
            state.todayLog?.let { log ->
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.todayStatsTitle, style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "${log.completedRepetitionsCount} ${strings.todayReps} • ${log.reviewedSegmentsCount} ${strings.todayReviewed}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentBuilderCard(
    selectedSurah: Surah?,
    fromAyah: Int,
    toAyah: Int,
    repetitionCount: Int,
    onOpenSurahPicker: () -> Unit,
    onUpdateRange: (Int, Int) -> Unit,
    onSelectRepetition: (Int) -> Unit,
    onStartTalqeen: () -> Unit,
    onSaveOnly: () -> Unit
) {
    val strings = LocalAppStrings.current
    val maxAyah = selectedSurah?.ayahCount ?: 286

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onOpenSurahPicker,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("mem_choose_surah_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = selectedSurah?.let {
                        "${strings.surahWord} ${it.nameArabic} (${it.ayahCount} ${strings.ayahUnit})"
                    } ?: strings.chooseSurah
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AyahStepperBox(
                    label = strings.fromAyah,
                    value = fromAyah,
                    onDecrement = { onUpdateRange((fromAyah - 1).coerceAtLeast(1), toAyah) },
                    onIncrement = { onUpdateRange((fromAyah + 1).coerceAtMost(maxAyah), toAyah) },
                    testTagPrefix = "from_ayah",
                    modifier = Modifier.weight(1f)
                )
                AyahStepperBox(
                    label = strings.toAyah,
                    value = toAyah,
                    onDecrement = { onUpdateRange(fromAyah, (toAyah - 1).coerceAtLeast(fromAyah)) },
                    onIncrement = { onUpdateRange(fromAyah, (toAyah + 1).coerceAtMost(maxAyah)) },
                    testTagPrefix = "to_ayah",
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strings.repsPerAyah, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3, 5, 7).forEach { count ->
                        FilterChip(
                            selected = repetitionCount == count,
                            onClick = { onSelectRepetition(count) },
                            label = { Text("${count}x") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("rep_chip_$count")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartTalqeen,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("mem_start_talqeen_plan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Text(strings.addAndStartTalqeen)
                }
                FilledTonalButton(
                    onClick = onSaveOnly,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mem_save_plan_button")
                ) {
                    Text(strings.addSegmentOnly)
                }
            }
        }
    }
}

@Composable
private fun AyahStepperBox(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_dec")
                ) {
                    Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_inc")
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun TalqeenControlCard(
    state: MemorizationUiState,
    surahName: String,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onAdvance: () -> Unit,
    onMarkMemorized: () -> Unit
) {
    val strings = LocalAppStrings.current
    val talqeen = state.talqeen
    val activeAyahNum = state.activeSegmentAyahs.getOrNull(talqeen.currentAyahIndex)?.ayahNumber
        ?: state.fromAyah

    val extended = LocalSihamExtendedColors.current
    val accentColor = if (extended.isDarkSurface) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("talqeen_control_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Text(strings.talqeenTitle, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "${strings.surahWord} $surahName (${state.fromAyah}-${state.toAyah})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Text(
                text = "${strings.reciterFromAudioSettings} ${state.selectedReciter.nameArabic}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("talqeen_reciter_label")
            )

            val phaseLabel = when (talqeen.phase) {
                TalqeenPhase.IDLE -> null
                TalqeenPhase.PLAYING_AUDIO ->
                    "${strings.phasePlayingAudio} (${strings.ayahWord} $activeAyahNum • ${talqeen.currentRepetition}/${talqeen.totalRepetitions})"
                TalqeenPhase.FIRST_WORD_PROMPT ->
                    "${strings.phaseFirstWord} (${strings.ayahWord} $activeAyahNum • ${talqeen.currentRepetition}/${talqeen.totalRepetitions})"
                TalqeenPhase.FULL_REVEAL ->
                    "${strings.phaseFullReveal} (${strings.ayahWord} $activeAyahNum • ${talqeen.currentRepetition}/${talqeen.totalRepetitions})"
                TalqeenPhase.COMPLETED -> strings.markMemorizedBtn
            }
            if (phaseLabel != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                            .testTag("talqeen_phase_banner")
                    )
                }
            }

            if (talqeen.audioNotice != null) {
                Text(
                    text = talqeen.audioNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (talqeen.isRunning) {
                    FilledTonalButton(
                        onClick = onAdvance,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("talqeen_next_step_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(strings.nextStep)
                    }
                    OutlinedButton(
                        onClick = onStop,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("talqeen_stop_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.stopTalqeen)
                    }
                } else {
                    Button(
                        onClick = onStart,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("talqeen_start_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(strings.startTalqeen)
                    }
                }
            }

            FilledTonalButton(
                onClick = onMarkMemorized,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("mark_segment_memorized_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(strings.markMemorizedBtn)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HideLevelSelectorCard(
    selectedLevel: AyahHideLevel,
    onSelectLevel: (AyahHideLevel) -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hide_level_selector_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(strings.hideLevelsTitle, style = MaterialTheme.typography.labelLarge)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AyahHideLevel.entries.forEach { level ->
                    FilterChip(
                        selected = selectedLevel == level,
                        onClick = { onSelectLevel(level) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hide_level_${level.name.lowercase()}"),
                        label = { Text(strings.hideLevelLabel(level)) }
                    )
                }
            }
            Text(
                text = strings.tapToPeekHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PracticeAyahCard(
    ayah: Ayah,
    hideLevel: AyahHideLevel,
    isPeeked: Boolean,
    onTogglePeek: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val effectiveLevel = if (isPeeked) AyahHideLevel.FULL else hideLevel
    val formattedText = remember(ayah.textUthmani, effectiveLevel) {
        AyahHidingFormatter.format(ayah.textUthmani, effectiveLevel)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onTogglePeek)
            .testTag("mem_ayah_card_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RubElHizbBadge(number = ayah.ayahNumber, size = 34.dp)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = formattedText + formatAyahMarker(ayah.ayahNumber),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = AmiriQuranFontFamily,
                        fontSize = 22.sp,
                        lineHeight = 38.sp,
                        color = extended.readingInk
                    ),
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f)
                )
            }
            Icon(
                imageVector = if (effectiveLevel == AyahHideLevel.FULL) {
                    Icons.Rounded.Visibility
                } else {
                    Icons.Rounded.VisibilityOff
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SegmentReviewCard(
    segment: MemorizationSegment,
    isDue: Boolean,
    onPractice: () -> Unit,
    onCorrect: () -> Unit,
    onWrong: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val intervalDays = SpacedRepetitionScheduler.intervalDaysForLevel(segment.srsLevel)
    val intervalText = strings.intervalLabel(intervalDays)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("review_segment_${segment.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isDue) extended.selectedAyahSurface else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isDue) 2.dp else 1.dp,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.surahWord} ${segment.surahNameArabic} (${segment.startAyah} - ${segment.endAyah})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${if (segment.isMemorized) strings.memorizedStatus else strings.inProgressStatus} • $intervalText • ${segment.repetitionCount}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = strings.deleteLabel,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPractice,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("segment_practice_${segment.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(strings.practiceNow)
                }
                Button(
                    onClick = onCorrect,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("review_correct_${segment.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(strings.answerCorrect)
                }
                OutlinedButton(
                    onClick = onWrong,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("review_wrong_${segment.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.size(2.dp))
                    Text(strings.answerWrong, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EmptyNoticeCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
