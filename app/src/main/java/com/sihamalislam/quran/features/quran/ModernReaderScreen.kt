package com.sihamalislam.quran.features.quran

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.SurahHeaderBanner
import com.sihamalislam.quran.core.design.components.formatAyahMarker
import com.sihamalislam.quran.core.design.components.toArabicDigits
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.ReadingDisplayMode
import com.sihamalislam.quran.core.domain.model.ReadingThemeMode
import com.sihamalislam.quran.core.domain.model.Surah
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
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
                onSelectAyah = viewModel::selectAyah,
                onSavePosition = viewModel::saveCurrentPosition,
                onToggleBookmark = viewModel::toggleBookmark,
                onSetHighlight = viewModel::setHighlight,
                onSaveNote = viewModel::saveNote,
                onFontSizeChange = viewModel::setFontSizeSp,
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

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
private fun ModernReaderContent(
    state: ReaderUiState,
    onNavigateBack: () -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onSelectAyah: (Ayah?) -> Unit,
    onSavePosition: (Int, Int, Int) -> Unit,
    onToggleBookmark: (Ayah) -> Unit,
    onSetHighlight: (Ayah, HighlightColor?) -> Unit,
    onSaveNote: (Ayah, String) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (Float) -> Unit,
    onThemeModeChange: (ReadingThemeMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onDisplayModeChange: (ReadingDisplayMode) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = LocalSihamExtendedColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showSettingsSheet by remember { mutableStateOf(false) }
    var showSurahPickerSheet by remember { mutableStateOf(false) }
    var showModeHonestyDialog by remember { mutableStateOf(false) }
    var editingNoteForAyah by remember { mutableStateOf<Ayah?>(null) }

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

    // Automatically persist reading position while user scrolls
    LaunchedEffect(listState, state.ayahs, state.currentSurahNumber) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .debounce(400)
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (state.ayahs.isNotEmpty()) {
                    val ayahIdx = (index - 1).coerceIn(0, state.ayahs.lastIndex)
                    val ayah = state.ayahs[ayahIdx]
                    onSavePosition(ayah.surahNumber, ayah.ayahNumber, offset)
                }
            }
    }

    val firstVisibleAyah = remember(listState.firstVisibleItemIndex, state.ayahs) {
        if (state.ayahs.isEmpty()) null
        else state.ayahs[(listState.firstVisibleItemIndex - 1).coerceIn(0, state.ayahs.lastIndex)]
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("modern_reader_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = extended.readingPaper,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            AnimatedVisibility(visible = !state.isFullscreen) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("reader_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "العودة للرئيسية"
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
                                maxLines = 1
                            )
                            val metaText = firstVisibleAyah?.let {
                                "الجزء ${it.juz.toArabicDigits()} • الحزب ${it.hizb.toArabicDigits()} • صفحة ${it.page.toArabicDigits()}"
                            } ?: "اضغط لاختيار السورة"
                            Text(
                                text = metaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showModeHonestyDialog = true },
                            modifier = Modifier.testTag("switch_reading_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "تغيير وضع القراءة"
                            )
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("reader_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "إعدادات الخط والمظهر"
                            )
                        }
                        IconButton(
                            onClick = onToggleFullscreen,
                            modifier = Modifier.testTag("reader_fullscreen_button")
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
            AnimatedVisibility(visible = !state.isFullscreen) {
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
                    val isSelected = state.selectedAyah?.ayahNumber == ayah.ayahNumber
                    val isBookmarked = state.bookmarksForSurah.contains(ayah.ayahNumber)
                    val highlight = state.highlightsForSurah[ayah.ayahNumber]
                    val note = state.notesForSurah[ayah.ayahNumber]

                    AyahReadingRow(
                        ayah = ayah,
                        fontSizeSp = state.preferences.fontSizeSp,
                        lineSpacingMultiplier = state.preferences.lineSpacingMultiplier,
                        isSelected = isSelected,
                        isBookmarked = isBookmarked,
                        highlightColor = highlight?.color,
                        hasNote = note != null,
                        noteText = note?.noteText,
                        onClick = {
                            onSelectAyah(if (isSelected) null else ayah)
                        }
                    )
                }
            }
        }
    }

    // Ayah Actions Sheet when an Ayah is selected
    val activeAyah = state.selectedAyah
    if (activeAyah != null) {
        val isBookmarked = state.bookmarksForSurah.contains(activeAyah.ayahNumber)
        val activeHighlight = state.highlightsForSurah[activeAyah.ayahNumber]?.color
        val existingNote = state.notesForSurah[activeAyah.ayahNumber]?.noteText.orEmpty()
        val surahName = state.currentSurah?.nameArabic ?: activeAyah.surahNumber.toString()

        ModalBottomSheet(
            onDismissRequest = { onSelectAyah(null) },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سورة $surahName • الآية ${activeAyah.ayahNumber.toArabicDigits()}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ج ${activeAyah.juz.toArabicDigits()} • ص ${activeAyah.page.toArabicDigits()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                            val citation = "${activeAyah.textUthmani}\n[سورة $surahName: ${activeAyah.ayahNumber.toArabicDigits()}]"
                            copyToClipboard(context, citation)
                            onSelectAyah(null)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("تم نسخ الآية بالرسم العثماني")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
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
                            val citation = "${activeAyah.textUthmani}\n[سورة $surahName: ${activeAyah.ayahNumber.toArabicDigits()}]"
                            shareText(context, citation)
                            onSelectAyah(null)
                        },
                        modifier = Modifier
                            .weight(1f)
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
                Text("ملاحظة على الآية ${noteAyah.ayahNumber.toArabicDigits()}")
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
                    text = "إعدادات القراءة الحديثة",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "حجم الخط العثماني: ${state.preferences.fontSizeSp.toInt().toArabicDigits()} نقطة",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = state.preferences.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 20f..38f,
                    modifier = Modifier.testTag("font_size_slider")
                )

                Text(
                    text = "تباعد الأسطر: ${String.format("%.1f", state.preferences.lineSpacingMultiplier)}",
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
                    IconButton(onClick = { showSurahPickerSheet = false }) {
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
                                    text = "${surah.ayahCount.toArabicDigits()} آية",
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
                        text = "وضع مصحف المدينة بتخطيط الصفحات الأصلي (٦٠٤ صفحة) يتطلب حزم بيانات إحداثيات/صور صفحات مرخصة لم تُضمّن بعد في هذه المرحلة (مجدولة للمرحلة السابعة). حفاظًا على الأمانة العلمية لا نحاكي التخطيط تقريبًا.",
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

@Composable
private fun AyahReadingRow(
    ayah: Ayah,
    fontSizeSp: Float,
    lineSpacingMultiplier: Float,
    isSelected: Boolean,
    isBookmarked: Boolean,
    highlightColor: HighlightColor?,
    hasNote: Boolean,
    noteText: String?,
    onClick: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    val backgroundColor = when {
        isSelected -> extended.selectedAyahSurface
        highlightColor != null -> Color(highlightColor.hex)
        else -> Color.Transparent
    }
    val displayText = remember(ayah.surahNumber, ayah.ayahNumber, ayah.textUthmani) {
        formatDisplayUthmaniText(ayah)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("ayah_item_${ayah.surahNumber}_${ayah.ayahNumber}"),
        color = backgroundColor,
        shape = RoundedCornerShape(14.dp),
        border = if (isSelected) {
            BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.65f))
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
                            onClick = onClick,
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
                            onClick = onClick,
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
