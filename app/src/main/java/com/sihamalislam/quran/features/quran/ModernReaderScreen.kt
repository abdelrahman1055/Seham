package com.sihamalislam.quran.features.quran

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.SurahHeaderBanner
import com.sihamalislam.quran.core.design.components.formatAyahMarker
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.AmiriFontFamily
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.player.AudioPlaybackState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernReaderScreen(
    viewModel: ModernReaderViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Keep screen awake during reading when enabled
    DisposableEffect(state.preferences.keepScreenOn, context) {
        val window = (context as? Activity)?.window
        if (state.preferences.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
            ModernReaderContent(
                state = state,
                onNavigateBack = onNavigateBack,
                onOpenSurah = viewModel::openSurah,
                onTopPlayClicked = viewModel::onTopPlayClicked,
                onAyahTap = viewModel::onAyahTapped,
                onAyahLongPress = viewModel::onAyahLongPressed,
                onOpenAyahSheet = viewModel::openAyahSheet,
                onDismissAyahSheet = viewModel::dismissAyahSheet,
                onRetryTafsir = viewModel::retryLoadTafsir,
                onPlayAyahFromSheet = viewModel::playAyahFromSheet,
                onToggleReaderPlayPause = viewModel::toggleReaderPlayPause,
                onNextReaderAyah = viewModel::playNextReaderAyah,
                onPrevReaderAyah = viewModel::playPreviousReaderAyah,
                onToggleReaderRepeat = viewModel::toggleReaderRepeat,
                onSpeedChange = viewModel::setPlaybackSpeed,
                onDismissReaderPlayer = viewModel::dismissReaderPlayer,
                onRetryReaderPlayback = viewModel::retryReaderPlayback,
                onClearAudioError = viewModel::clearAudioError,
                onSavePosition = viewModel::saveCurrentPosition,
                onToggleBookmark = viewModel::toggleBookmark,
                onSetHighlight = viewModel::setHighlight,
                onSaveNote = viewModel::saveNote,
                onFontSizeChange = viewModel::setFontSizeSp,
                onFontPresetChange = viewModel::setFontSizePreset,
                onLineSpacingChange = viewModel::setLineSpacing,
                onThemeModeChange = viewModel::setThemeMode,
                onKeepScreenOnChange = viewModel::setKeepScreenOn,
                onDisplayModeChange = viewModel::setDisplayMode,
                onToggleFullscreen = viewModel::toggleFullscreen,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModernReaderContent(
    state: ReaderUiState,
    onNavigateBack: () -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onTopPlayClicked: () -> Unit,
    onAyahTap: (Ayah) -> Unit,
    onAyahLongPress: (Ayah) -> Unit,
    onOpenAyahSheet: (Ayah) -> Unit,
    onDismissAyahSheet: () -> Unit,
    onRetryTafsir: () -> Unit,
    onPlayAyahFromSheet: (Ayah) -> Unit,
    onToggleReaderPlayPause: () -> Unit,
    onNextReaderAyah: () -> Unit,
    onPrevReaderAyah: () -> Unit,
    onToggleReaderRepeat: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onDismissReaderPlayer: () -> Unit,
    onRetryReaderPlayback: () -> Unit,
    onClearAudioError: () -> Unit,
    onSavePosition: (Int, Int, Int) -> Unit,
    onToggleBookmark: (Ayah) -> Unit,
    onSetHighlight: (Ayah, HighlightColor?) -> Unit,
    onSaveNote: (Ayah, String) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onFontPresetChange: (ReadingFontSizePreset) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onThemeModeChange: (ReadingThemeMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDisplayModeChange: (ReadingDisplayMode) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSurahPickerSheet by remember { mutableStateOf(false) }
    var showModeHonestyDialog by remember { mutableStateOf(false) }
    var editingNoteForAyah by remember { mutableStateOf<Ayah?>(null) }
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun requestNotificationIfNeeded() {
        if (askedNotificationPermission) return
        askedNotificationPermission = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Scroll to requested ayah whenever Surah loads and targetAyahNumber > 1
    LaunchedEffect(state.currentSurahNumber, state.targetAyahNumber, state.ayahs.size) {
        if (state.ayahs.isNotEmpty() && state.targetAyahNumber > 1) {
            val targetIdx = state.ayahs.indexOfFirst { it.ayahNumber == state.targetAyahNumber }
            if (targetIdx >= 0) {
                // +1 accounts for SurahHeaderBanner item at index 0
                listState.scrollToItem(targetIdx + 1)
            }
        } else if (state.ayahs.isNotEmpty() && state.targetAyahNumber == 1) {
            listState.scrollToItem(0)
        }
    }

    // Smoothly auto-scroll & center the currently recited ayah in viewport
    LaunchedEffect(
        state.audioPlayback.readerActiveSurahNumber,
        state.audioPlayback.readerActiveAyahNumber
    ) {
        val activeSurah = state.audioPlayback.readerActiveSurahNumber
        val activeAyah = state.audioPlayback.readerActiveAyahNumber
        if (activeSurah == state.currentSurahNumber && activeAyah != null && state.ayahs.isNotEmpty()) {
            val idx = state.ayahs.indexOfFirst { it.ayahNumber == activeAyah }
            if (idx >= 0) {
                val itemIndex = idx + 1
                val initialInfo = listState.layoutInfo
                val viewportHeight =
                    (initialInfo.viewportEndOffset - initialInfo.viewportStartOffset).coerceAtLeast(0)
                val visibleBefore = initialInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }
                if (visibleBefore == null) {
                    listState.animateScrollToItem(itemIndex)
                }
                val afterInfo = listState.layoutInfo
                val visibleAfter = afterInfo.visibleItemsInfo.firstOrNull { it.index == itemIndex }
                if (visibleAfter != null && viewportHeight > 0) {
                    val desiredTop = (viewportHeight - visibleAfter.size) / 2
                    val delta = (visibleAfter.offset - desiredTop).toFloat()
                    if (abs(delta) > 6f) {
                        listState.animateScrollBy(delta)
                    }
                }
            }
        }
    }

    // Show offline/playback snackbar notice without disturbing reading UI
    LaunchedEffect(state.audioPlayback.errorMessage) {
        val msg = state.audioPlayback.errorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearAudioError()
        }
    }

    // Determine centered visible Ayah (uses viewport midpoint so scrolling near bottom selects middle Ayah)
    val centeredVisibleAyah by remember(state.ayahs, state.currentSurah != null) {
        derivedStateOf {
            val ayahs = state.ayahs
            if (ayahs.isEmpty()) {
                null
            } else {
                val layoutInfo = listState.layoutInfo
                val visible = layoutInfo.visibleItemsInfo
                if (visible.isEmpty()) {
                    ayahs.firstOrNull()
                } else {
                    val viewportCenter =
                        (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                    val headerCount = if (state.currentSurah != null) 1 else 0
                    val ayahItems = visible.filter {
                        it.index >= headerCount && (it.index - headerCount) in ayahs.indices
                    }
                    val targetItem = ayahItems.minByOrNull { item ->
                        val itemCenter = item.offset + item.size / 2
                        abs(itemCenter - viewportCenter)
                    }
                    if (targetItem != null) {
                        ayahs[targetItem.index - headerCount]
                    } else {
                        val fallbackIdx = (listState.firstVisibleItemIndex - headerCount)
                            .coerceIn(0, ayahs.lastIndex)
                        ayahs[fallbackIdx]
                    }
                }
            }
        }
    }

    // Update reading position ONLY after Ayah remains visible > 3 seconds
    LaunchedEffect(centeredVisibleAyah?.surahNumber, centeredVisibleAyah?.ayahNumber) {
        val ayah = centeredVisibleAyah ?: return@LaunchedEffect
        delay(3000L)
        onSavePosition(ayah.surahNumber, ayah.ayahNumber, 0)
    }

    // Also update reading position when exiting Surah screen
    val latestCenteredAyah by rememberUpdatedState(centeredVisibleAyah)
    val latestSavePosition by rememberUpdatedState(onSavePosition)
    DisposableEffect(Unit) {
        onDispose {
            latestCenteredAyah?.let { ayah ->
                latestSavePosition(ayah.surahNumber, ayah.ayahNumber, 0)
            }
        }
    }

    val firstVisibleAyah = centeredVisibleAyah ?: remember(listState.firstVisibleItemIndex, state.ayahs) {
        if (state.ayahs.isEmpty()) null
        else state.ayahs[(listState.firstVisibleItemIndex - 1).coerceIn(0, state.ayahs.lastIndex)]
    }

    val reciterName = remember(state.audioPlayback.reciterId) {
        RecitersCatalog.findById(state.audioPlayback.reciterId).nameArabic
    }

    val isTopPlayingThisSurah = state.audioPlayback.hasReaderSession &&
        state.audioPlayback.readerActiveSurahNumber == state.currentSurahNumber &&
        (state.audioPlayback.isPlaying || state.audioPlayback.isBuffering)

    val isTopPausedThisSurah = state.audioPlayback.readerPausedSurahNumber == state.currentSurahNumber &&
        state.audioPlayback.readerPausedAyahNumber != null &&
        !isTopPlayingThisSurah

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("modern_reader_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = extended.readingPaper,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AnimatedVisibility(
                visible = !state.isFullscreen,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
            ) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                latestCenteredAyah?.let { onSavePosition(it.surahNumber, it.ayahNumber, 0) }
                                onNavigateBack()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.backContentDesc
                            )
                        }
                    },
                    title = {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSurahPickerSheet = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = state.currentSurah?.let { "سورة ${it.nameArabic}" } ?: "القرآن الكريم",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val metaText = firstVisibleAyah?.let {
                                "الجزء ${it.juz} • صفحة ${it.page}"
                            } ?: "اضغط لاختيار السورة"
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = {
                                val target = centeredVisibleAyah ?: state.ayahs.firstOrNull()
                                if (target != null) {
                                    onSavePosition(target.surahNumber, target.ayahNumber, 0)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${strings.positionSavedSnackbar}: سورة ${state.currentSurah?.nameArabic ?: target.surahNumber} - آية ${target.ayahNumber}"
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reader_save_position_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(strings.bookmarkPositionButton, style = MaterialTheme.typography.labelLarge)
                        }

                        FilledTonalIconButton(
                            onClick = {
                                requestNotificationIfNeeded()
                                onTopPlayClicked()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_top_play_button")
                        ) {
                            Icon(
                                imageVector = if (isTopPlayingThisSurah) {
                                    Icons.Rounded.Pause
                                } else {
                                    Icons.Rounded.PlayArrow
                                },
                                contentDescription = when {
                                    isTopPlayingThisSurah -> strings.pauseSurahLabel
                                    isTopPausedThisSurah -> strings.resumeSurahLabel
                                    else -> strings.playSurahLabel
                                }
                            )
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "إعدادات الخط والمظهر"
                            )
                        }
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "ملء الشاشة"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = state.audioPlayback.hasReaderSession,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
                ) {
                    ReaderBottomMiniPlayer(
                        playback = state.audioPlayback,
                        reciterName = reciterName,
                        onTogglePlayPause = {
                            requestNotificationIfNeeded()
                            onToggleReaderPlayPause()
                        },
                        onNextAyah = onNextReaderAyah,
                        onPrevAyah = onPrevReaderAyah,
                        onToggleRepeat = onToggleReaderRepeat,
                        onSpeedChange = onSpeedChange,
                        onRetry = onRetryReaderPlayback,
                        onDismiss = onDismissReaderPlayer
                    )
                }

                AnimatedVisibility(
                    visible = !state.isFullscreen,
                    enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
                ) {
                    BottomAppBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    if (state.currentSurahNumber > 1) {
                                        onOpenSurah(state.currentSurahNumber - 1, 1)
                                    }
                                },
                                enabled = state.currentSurahNumber > 1,
                                modifier = Modifier.testTag("prev_surah_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                    contentDescription = null
                                )
                                Text("السورة السابقة")
                            }

                            OutlinedButton(
                                onClick = { showModeHonestyDialog = true },
                                modifier = Modifier.testTag("reading_mode_pill_button")
                            ) {
                                Text(
                                    text = "تغيير وضع القراءة",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    if (state.currentSurahNumber < 114) {
                                        onOpenSurah(state.currentSurahNumber + 1, 1)
                                    }
                                },
                                enabled = state.currentSurahNumber < 114,
                                modifier = Modifier.testTag("next_surah_button")
                            ) {
                                Text("السورة التالية")
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                    contentDescription = null
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (state.isFullscreen) {
                FloatingActionButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("exit_fullscreen_fab"),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = "الخروج من ملء الشاشة"
                    )
                }
            }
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.currentSurah?.let { surah ->
                    item(key = "surah_header_${surah.number}") {
                        SurahHeaderBanner(surah = surah)
                    }
                }

                items(
                    items = state.ayahs,
                    key = { "ayah_${it.globalIndex}" }
                ) { ayah ->
                    val isSheetSelected = state.selectedAyah?.ayahNumber == ayah.ayahNumber
                    val isAudioActive = state.audioPlayback.hasReaderSession &&
                        state.audioPlayback.readerActiveSurahNumber == ayah.surahNumber &&
                        state.audioPlayback.readerActiveAyahNumber == ayah.ayahNumber &&
                        (state.audioPlayback.isPlaying || state.audioPlayback.isBuffering)
                    val isBookmarked = state.bookmarksForSurah.contains(ayah.ayahNumber)
                    val highlight = state.highlightsForSurah[ayah.ayahNumber]
                    val note = state.notesForSurah[ayah.ayahNumber]

                    AyahReadingRow(
                        ayah = ayah,
                        fontSizeSp = state.preferences.fontSizeSp,
                        lineSpacingMultiplier = state.preferences.lineSpacingMultiplier,
                        isSelected = isSheetSelected,
                        isAudioActive = isAudioActive,
                        isAudioPlaying = isAudioActive && state.audioPlayback.isPlaying,
                        isAudioBuffering = isAudioActive && state.audioPlayback.isBuffering,
                        reciterName = reciterName,
                        isBookmarked = isBookmarked,
                        highlightColor = highlight?.color,
                        hasNote = note != null,
                        noteText = note?.noteText,
                        onClick = {
                            if (state.preferences.tapToPlayAyahEnabled) {
                                requestNotificationIfNeeded()
                            }
                            onAyahTap(ayah)
                        },
                        onLongClick = { onAyahLongPress(ayah) },
                        onOpenTools = { onOpenAyahSheet(ayah) }
                    )
                }
            }
        }
    }

    // Long-press Bottom Sheet: Al-Tafsir Al-Muyassar + Ayah Tools
    val activeAyah = state.selectedAyah
    if (activeAyah != null) {
        val isBookmarked = state.bookmarksForSurah.contains(activeAyah.ayahNumber)
        val activeHighlight = state.highlightsForSurah[activeAyah.ayahNumber]?.color
        val existingNote = state.notesForSurah[activeAyah.ayahNumber]?.noteText.orEmpty()
        val surahName = state.currentSurah?.nameArabic ?: activeAyah.surahNumber.toString()

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissAyahSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.surahWord} $surahName • ${strings.ayahWord} ${activeAyah.ayahNumber}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("tafsir_sheet_header")
                        )
                        Text(
                            text = "ج ${activeAyah.juz} • ص ${activeAyah.page}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismissAyahSheet,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_tafsir_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeSheetButton
                        )
                    }
                }

                // Uthmani Ayah text above in Mushaf font (always RTL)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extended.readingPaper,
                        tonalElevation = 1.dp
                    ) {
                        Text(
                            text = formatDisplayUthmaniText(activeAyah) + formatAyahMarker(activeAyah.ayahNumber),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = AmiriQuranFontFamily,
                                fontSize = 22.sp,
                                lineHeight = 38.sp,
                                color = extended.readingInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("tafsir_sheet_ayah_text")
                        )
                    }
                }

                // Al-Tafsir Al-Muyassar Card (always RTL Arabic)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tafsir_sheet_section")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.tafsirMuyassarTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            when (val tafsir = state.tafsirState) {
                                is AyahTafsirState.Loading, AyahTafsirState.Idle -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                        Spacer(modifier = Modifier.size(10.dp))
                                        Text(
                                            text = strings.tafsirLoadingText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                is AyahTafsirState.Available -> {
                                    Text(
                                        text = tafsir.text,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 19.sp,
                                            lineHeight = 33.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tafsir_content_text")
                                    )
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    )
                                    Text(
                                        text = strings.tafsirAttributionLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("tafsir_attribution_text")
                                    )
                                }

                                is AyahTafsirState.NotFound -> {
                                    Text(
                                        text = strings.tafsirNotFoundMessage,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("tafsir_not_found_text")
                                    )
                                }

                                is AyahTafsirState.Error -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.tafsirLoadErrorMessage,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.testTag("tafsir_error_text")
                                        )
                                        OutlinedButton(
                                            onClick = onRetryTafsir,
                                            modifier = Modifier.testTag("tafsir_retry_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .padding(end = 4.dp)
                                            )
                                            Text(strings.retryLabel)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sheet Copy, Share & Close buttons
                val formattedCitation = remember(activeAyah, state.tafsirState, surahName) {
                    val ayahPart = "${activeAyah.textUthmani}\n[سورة $surahName: ${activeAyah.ayahNumber}]"
                    val available = state.tafsirState as? AyahTafsirState.Available
                    if (available != null) {
                        "$ayahPart\n\n${strings.tafsirMuyassarTitle}:\n${available.text}\n\n${strings.tafsirAttributionLine}"
                    } else {
                        ayahPart
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            copyToClipboard(context, formattedCitation)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(strings.tafsirCopiedSnackbar)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_tafsir_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp)
                        )
                        Text(strings.copyTafsirButton, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = {
                            shareText(context, formattedCitation)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_tafsir_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp)
                        )
                        Text(strings.shareTafsirButton, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onDismissAyahSheet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("close_tafsir_action_button")
                    ) {
                        Text(strings.closeSheetButton, maxLines = 1)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                // Quick audio playback from sheet + existing Ayah tools
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.ayahToolsSectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            onDismissAyahSheet()
                            onPlayAyahFromSheet(activeAyah)
                        },
                        modifier = Modifier.testTag("sheet_play_ayah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(strings.playAyahLabel)
                    }
                }

                if (activeAyah.pauseMarks.isNotEmpty() || activeAyah.isSajdah) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (activeAyah.pauseMarks.isNotEmpty()) {
                                Text(
                                    text = "علامات الوقف في الآية: ${describePauseMarks(activeAyah.pauseMarks)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (activeAyah.isSajdah) {
                                Text(
                                    text = "موضع سجدة تلاوة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Highlight color swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تظليل:", style = MaterialTheme.typography.labelLarge)
                    HighlightColor.entries.forEach { color ->
                        val selectedSwatch = activeHighlight == color
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(color.hex).copy(alpha = 0.85f))
                                .border(
                                    width = if (selectedSwatch) 2.5.dp else 1.dp,
                                    color = if (selectedSwatch) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    onSetHighlight(activeAyah, if (selectedSwatch) null else color)
                                }
                                .testTag("highlight_swatch_${color.name.lowercase()}")
                        )
                    }
                    if (activeHighlight != null) {
                        TextButton(onClick = { onSetHighlight(activeAyah, null) }) {
                            Text("مسح")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            onToggleBookmark(activeAyah)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    if (isBookmarked) "تمت إزالة العلامة المرجعية" else "تم حفظ العلامة المرجعية"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(if (isBookmarked) "محفوظة" else "علامة")
                    }

                    FilledTonalButton(
                        onClick = { editingNoteForAyah = activeAyah },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(if (existingNote.isBlank()) "ملاحظة" else "تعديل الملاحظة")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val citation = "${activeAyah.textUthmani}\n[سورة $surahName: ${activeAyah.ayahNumber}]"
                            copyToClipboard(context, citation)
                            onDismissAyahSheet()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("تم نسخ الآية بالرسم العثماني")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("copy_ayah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text("نسخ")
                    }

                    OutlinedButton(
                        onClick = {
                            val citation = "${activeAyah.textUthmani}\n[سورة $surahName: ${activeAyah.ayahNumber}]"
                            shareText(context, citation)
                            onDismissAyahSheet()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_ayah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text("مشاركة")
                    }
                }
            }
        }
    }

    // Personal Note Dialog
    editingNoteForAyah?.let { noteAyah ->
        var noteDraft by remember(noteAyah) {
            mutableStateOf(state.notesForSurah[noteAyah.ayahNumber]?.noteText.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { editingNoteForAyah = null },
            title = {
                Text("ملاحظة على الآية ${noteAyah.ayahNumber}")
            },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ayah_note_input"),
                    minLines = 3,
                    maxLines = 6,
                    placeholder = { Text("اكتب خاطرة أو فائدة علمية هنا (محفوظة محليًا)...") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveNote(noteAyah, noteDraft)
                        editingNoteForAyah = null
                    },
                    modifier = Modifier.testTag("save_note_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNoteForAyah = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Display Settings Bottom Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إعدادات الخط والمظهر",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "${strings.fontSizeSectionTitle}: ${state.preferences.fontSizeSp.toInt()} نقطة",
                    style = MaterialTheme.typography.bodyMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingFontSizePreset.entries.forEach { preset ->
                        FilterChip(
                            selected = state.preferences.fontSizePreset == preset,
                            onClick = { onFontPresetChange(preset) },
                            label = { Text(preset.arabicLabel) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("reader_font_preset_${preset.name.lowercase()}")
                        )
                    }
                }
                Slider(
                    value = state.preferences.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 20f..38f,
                    modifier = Modifier.testTag("font_size_slider")
                )

                Text(
                    text = "تباعد الأسطر: ${String.format(java.util.Locale.US, "%.1f", state.preferences.lineSpacingMultiplier)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = state.preferences.lineSpacingMultiplier,
                    onValueChange = onLineSpacingChange,
                    valueRange = 1.5f..2.5f,
                    modifier = Modifier.testTag("line_spacing_slider")
                )

                Text("مظهر القراءة:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReadingThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.preferences.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.arabicLabel, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إبقاء الشاشة مضاءة أثناء القراءة", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = state.preferences.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange
                    )
                }
            }
        }
    }

    // Surah Picker Bottom Sheet
    if (showSurahPickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSurahPickerSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر السورة", style = MaterialTheme.typography.titleLarge)
                    IconButton(
                        onClick = { showSurahPickerSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(state.surahs, key = { it.number }) { surah ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showSurahPickerSheet = false
                                    onOpenSurah(surah.number, 1)
                                },
                            color = if (surah.number == state.currentSurahNumber) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    RubElHizbBadge(number = surah.number, size = 34.dp)
                                    Text(
                                        text = "سورة ${surah.nameArabic}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    text = "${surah.ayahCount} آية",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Honest Reading Mode Switcher Dialog (Modern vs Madinah Mushaf Page Layout)
    if (showModeHonestyDialog) {
        AlertDialog(
            onDismissRequest = { showModeHonestyDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("تغيير وضع القراءة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "الوضع الحالي: ${ReadingDisplayMode.MODERN.arabicLabel} (مفعّل في المرحلة الأولى).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "وضع مصحف المدينة بتخطيط الصفحات الأصلي (604 صفحة) يتطلب حزم بيانات إحداثيات/صور صفحات مرخصة لم تُضمّن بعد في هذه المرحلة (مجدولة للمرحلة السابعة). حفاظًا على الأمانة العلمية لا نحاكي التخطيط تقريبًا.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDisplayModeChange(ReadingDisplayMode.MODERN)
                        showModeHonestyDialog = false
                    }
                ) {
                    Text("الاستمرار في القراءة الحديثة")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AyahReadingRow(
    ayah: Ayah,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    isSelected: Boolean,
    isAudioActive: Boolean,
    isAudioPlaying: Boolean,
    isAudioBuffering: Boolean,
    reciterName: String,
    isBookmarked: Boolean,
    highlightColor: HighlightColor?,
    hasNote: Boolean,
    noteText: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenTools: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val strings = LocalAppStrings.current
    val highlighted = isSelected || isAudioActive
    val targetBackground = when {
        highlighted -> extended.selectedAyahSurface
        highlightColor != null -> Color(highlightColor.hex)
        else -> Color.Transparent
    }
    val backgroundColor by animateColorAsState(
        targetValue = targetBackground,
        label = "ayah_highlight_background"
    )
    val displayText = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textUthmani) {
        formatDisplayUthmaniText(ayah)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("ayah_item_${ayah.surahNumber}_${ayah.ayahNumber}"),
        color = backgroundColor,
        shape = RoundedCornerShape(14.dp),
        border = if (highlighted) {
            BorderStroke(
                width = if (isAudioActive) 2.dp else 1.dp,
                color = if (isAudioActive) extended.goldAccent else extended.goldAccent.copy(alpha = 0.65f)
            )
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isAudioActive) {
                val statusLabel = when {
                    isAudioBuffering -> strings.readerBufferingLabel
                    isAudioPlaying -> strings.readerNowPlaying
                    else -> strings.readerPausedLabel
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ayah_playing_badge_${ayah.surahNumber}_${ayah.ayahNumber}"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = statusLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$statusLabel • $reciterName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val annotated = buildAnnotatedString {
                append(displayText)
                withStyle(
                    SpanStyle(
                        color = extended.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(formatAyahMarker(ayah.ayahNumber))
                }
            }

            Text(
                text = annotated,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * lineSpacingMultiplier).sp,
                    color = extended.readingInk
                ),
                textAlign = TextAlign.Justify,
                modifier = Modifier.fillMaxWidth()
            )

            if (isBookmarked || hasNote || ayah.isSajdah || ayah.pauseMarks.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isBookmarked) {
                        AssistChip(
                            onClick = onOpenTools,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = "علامة مرجعية",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            },
                            label = { Text("مرجعية", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    if (ayah.isSajdah) {
                        AssistChip(
                            onClick = onOpenTools,
                            label = { Text("سجدة", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    if (ayah.pauseMarks.isNotEmpty()) {
                        Text(
                            text = "وقف: ${ayah.pauseMarks}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (hasNote && !noteText.isNullOrBlank()) {
                        Text(
                            text = "ملاحظة: $noteText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderBottomMiniPlayer(
    playback: AudioPlaybackState,
    reciterName: String,
    onTogglePlayPause: () -> Unit,
    onNextAyah: () -> Unit,
    onPrevAyah: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val extended = LocalSihamExtendedColors.current
    val activeAyahNum = playback.readerActiveAyahNumber
        ?: playback.readerPausedAyahNumber
        ?: playback.currentAyahNumber
    val statusText = when {
        playback.isBuffering -> strings.readerBufferingLabel
        playback.isPlaying -> reciterName
        else -> "${strings.readerPausedLabel} • $reciterName"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reader_ayah_mini_player"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (playback.isBuffering) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (playback.errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = playback.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reader_mini_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(strings.retryLabel, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                // Row 1: Surah & Ayah + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سورة ${playback.currentSurahName} • آية ${activeAyahNum}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("reader_mini_title")
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val speedOptions = listOf(
                            0.75f to "0.75x" to "reader_speed_0_75",
                            1.0f to "1x" to "reader_speed_1_0",
                            1.25f to "1.25x" to "reader_speed_1_25"
                        )
                        speedOptions.forEach { (speedPair, tag) ->
                            val (speedValue, speedLabel) = speedPair
                            val selected = abs(playback.playbackSpeed - speedValue) < 0.05f
                            FilterChip(
                                selected = selected,
                                onClick = { onSpeedChange(speedValue) },
                                label = {
                                    Text(
                                        text = speedLabel,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag(tag)
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_mini_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeMiniPlayerLabel
                            )
                        }
                    }
                }

                // Row 2: Previous, Play/Pause, Next, Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevAyah,
                        enabled = activeAyahNum > 1,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_mini_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = strings.prevAyahLabel
                        )
                    }

                    Spacer(modifier = Modifier.size(8.dp))

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_mini_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (playback.isPlaying || playback.isBuffering) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (playback.isPlaying || playback.isBuffering) {
                                strings.pauseAyahLabel
                            } else {
                                strings.playAyahLabel
                            }
                        )
                    }

                    Spacer(modifier = Modifier.size(8.dp))

                    IconButton(
                        onClick = onNextAyah,
                        enabled = activeAyahNum < playback.currentAyahCount,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_mini_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = strings.nextAyahLabel
                        )
                    }

                    Spacer(modifier = Modifier.size(8.dp))

                    IconButton(
                        onClick = onToggleRepeat,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (playback.readerRepeatSingleAyah) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            contentColor = if (playback.readerRepeatSingleAyah) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("reader_mini_repeat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RepeatOne,
                            contentDescription = strings.repeatAyahLabel
                        )
                    }
                }
            }
        }
    }
}

internal fun formatDisplayUthmaniText(ayah: Ayah): String {
    if (ayah.ayahNumber != 1 || ayah.surahNumber == 1 || ayah.surahNumber == 9) {
        return ayah.textUthmani
    }
    val prefixes = listOf(
        "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ ",
        "بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ "
    )
    for (prefix in prefixes) {
        if (ayah.textUthmani.startsWith(prefix)) {
            return ayah.textUthmani.removePrefix(prefix)
        }
    }
    return ayah.textUthmani
}

private fun describePauseMarks(marks: String): String {
    val labels = mutableListOf<String>()
    for (ch in marks) {
        when (ch) {
            '\u06D6' -> labels.add("ۖ الوصل أولى")
            '\u06D7' -> labels.add("ۗ الوقف أولى")
            '\u06D8' -> labels.add("ۘ وقف لازم")
            '\u06D9' -> labels.add("ۙ لا وقف")
            '\u06DA' -> labels.add("ۚ وقف جائز")
            '\u06DB' -> labels.add("ۛ تعانق الوقف")
            '\u06DC' -> labels.add("ۜ سكتة لطيفة")
        }
    }
    return labels.joinToString(" • ")
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("آية قرآنية", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "مشاركة الآية الكريمة"))
}
