package com.sihamalislam.quran.features.audio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderDelete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sihamalislam.quran.core.design.components.AudioSkeleton
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.components.RubElHizbBadge
import com.sihamalislam.quran.core.design.components.formatAyahMarker
import com.sihamalislam.quran.core.design.theme.AmiriQuranFontFamily
import com.sihamalislam.quran.core.design.theme.LocalSihamExtendedColors
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.DownloadStatus
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.RepeatModeOption
import com.sihamalislam.quran.core.domain.model.SurahAudioDownload
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.player.AudioPlaybackState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioScreen(
    viewModel: AudioViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val integrity = state.integrityState) {
        is QuranIntegrityState.Loading -> {
            AudioSkeleton(
                modifier = modifier.testTag("audio_loading_skeleton")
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
            AudioScreenContent(
                state = state,
                onNavigateBack = onNavigateBack,
                onSelectSurah = viewModel::selectSurah,
                onSelectReciter = viewModel::selectReciter,
                onPlayOrToggleAyah = viewModel::playOrToggleAyah,
                onTogglePlayPause = viewModel::togglePlayPause,
                onNextAyah = viewModel::playNextAyah,
                onPrevAyah = viewModel::playPreviousAyah,
                onResumeSaved = viewModel::resumeSaved,
                onRetryPlayback = viewModel::retryPlayback,
                onSpeedChange = viewModel::setSpeed,
                onRepeatChange = viewModel::setRepeatConfig,
                onRequestDownloadSize = viewModel::requestDownloadSizePrompt,
                onConfirmDownload = viewModel::confirmDownloadSurah,
                onDismissDownloadPrompt = viewModel::dismissDownloadPrompt,
                onCancelDownload = viewModel::cancelDownload,
                onDeleteDownload = viewModel::deleteDownload,
                onClearDownloadError = viewModel::clearDownloadError,
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioScreenContent(
    state: AudioUiState,
    onNavigateBack: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectReciter: (String) -> Unit,
    onPlayOrToggleAyah: (Ayah) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextAyah: () -> Unit,
    onPrevAyah: () -> Unit,
    onResumeSaved: () -> Unit,
    onRetryPlayback: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onRepeatChange: (RepeatModeOption, Int, Int) -> Unit,
    onRequestDownloadSize: () -> Unit,
    onConfirmDownload: () -> Unit,
    onDismissDownloadPrompt: () -> Unit,
    onCancelDownload: (String, Int) -> Unit,
    onDeleteDownload: (String, Int) -> Unit,
    onClearDownloadError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSurahPicker by remember { mutableStateOf(false) }
    var showDownloadsManager by remember { mutableStateOf(false) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    fun requestNotificationIfNeeded() {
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

    val currentDownload = state.downloadsForReciter[state.selectedSurahNumber]

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("audio_screen"),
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
                            .testTag("audio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "العودة"
                        )
                    }
                },
                title = {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSurahPicker = true }
                    ) {
                        Text(
                            text = state.selectedSurah?.let { "تلاوة سورة ${it.nameArabic}" }
                                ?: "التلاوات الصوتية",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "اضغط لاختيار السورة • مصدر الصوت everyayah.com",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDownloadsManager = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_downloads_manager_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderDelete,
                            contentDescription = "إدارة التحميلات"
                        )
                    }
                }
            )
        },
        bottomBar = {
            PersistentAudioPlayerBar(
                playback = state.playback,
                onTogglePlayPause = {
                    requestNotificationIfNeeded()
                    onTogglePlayPause()
                },
                onNext = onNextAyah,
                onPrev = onPrevAyah,
                onRetry = onRetryPlayback,
                onOpenRepeat = { showRepeatDialog = true },
                onOpenSpeed = { showSpeedDialog = true }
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    // Reciter chips
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختيار القارئ:", style = MaterialTheme.typography.labelLarge)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RecitersCatalog.reciters.forEach { reciter ->
                                FilterChip(
                                    selected = state.playback.reciterId == reciter.id,
                                    onClick = { onSelectReciter(reciter.id) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("reciter_chip_${reciter.id}"),
                                    label = { Text(reciter.nameArabic) }
                                )
                            }
                        }
                    }
                }

                item {
                    // Saved Listening Resume + Offline Surah Download Action Card
                    SurahAudioControlsCard(
                        surahName = state.selectedSurah?.nameArabic ?: "",
                        playback = state.playback,
                        download = currentDownload,
                        isEstimatingSize = state.isEstimatingSize,
                        downloadError = state.downloadErrorMessage,
                        onResumeSaved = {
                            requestNotificationIfNeeded()
                            onSelectSurah(state.playback.currentSurahNumber)
                            onResumeSaved()
                        },
                        onRequestDownload = onRequestDownloadSize,
                        onCancelDownload = {
                            onCancelDownload(state.playback.reciterId, state.selectedSurahNumber)
                        },
                        onDeleteDownload = {
                            onDeleteDownload(state.playback.reciterId, state.selectedSurahNumber)
                        },
                        onDismissError = onClearDownloadError
                    )
                }

                items(
                    items = state.ayahs,
                    key = { "audio_ayah_${it.globalIndex}" }
                ) { ayah ->
                    val isCurrentAyah = state.playback.currentSurahNumber == ayah.surahNumber &&
                        state.playback.currentAyahNumber == ayah.ayahNumber
                    val isPlayingThis = isCurrentAyah && state.playback.isPlaying

                    AudioAyahCard(
                        ayah = ayah,
                        isCurrent = isCurrentAyah,
                        isPlaying = isPlayingThis,
                        onPlayClick = {
                            requestNotificationIfNeeded()
                            onPlayOrToggleAyah(ayah)
                        }
                    )
                }
            }
        }
    }

    // Confirm download size dialog BEFORE downloading
    state.pendingDownloadPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = onDismissDownloadPrompt,
            icon = { Icon(imageVector = Icons.Rounded.Download, contentDescription = null) },
            title = { Text("تحميل سورة ${prompt.surah.nameArabic} أوفلاين") },
            text = {
                val sizeLabel = formatBytesReadable(prompt.estimate.totalBytes)
                val exactness = if (prompt.estimate.isExact) "الحجم الدقيق" else "الحجم التقديري"
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("القارئ: ${prompt.reciter.nameArabic}")
                    Text("عدد الآيات: ${prompt.surah.ayahCount}")
                    Text("$exactness: $sizeLabel", fontWeight = FontWeight.Bold)
                    Text(
                        "المصدر: everyayah.com (للاستماع الشخصي غير التجاري أوفلاين داخل التطبيق).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDownload,
                    modifier = Modifier.testTag("confirm_surah_download_button")
                ) {
                    Text("بدء التحميل")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDownloadPrompt) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Repeat mode & Ayah range dialog
    if (showRepeatDialog) {
        val maxAyah = (state.selectedSurah?.ayahCount ?: state.playback.currentAyahCount).coerceAtLeast(1)
        var selectedMode by remember(state.playback.repeatMode) { mutableStateOf(state.playback.repeatMode) }
        var startDraft by remember(state.playback.rangeStartAyah) {
            mutableStateOf(state.playback.rangeStartAyah.toString())
        }
        var endDraft by remember(state.playback.rangeEndAyah) {
            mutableStateOf(state.playback.rangeEndAyah.coerceAtMost(maxAyah).toString())
        }

        AlertDialog(
            onDismissRequest = { showRepeatDialog = false },
            title = { Text("إعدادات التكرار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RepeatModeOption.entries.forEach { option ->
                        FilterChip(
                            selected = selectedMode == option,
                            onClick = { selectedMode = option },
                            label = { Text(option.arabicLabel) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("repeat_option_${option.name.lowercase()}")
                        )
                    }
                    if (selectedMode == RepeatModeOption.AYAH_RANGE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = startDraft,
                                onValueChange = { startDraft = it.filter(Char::isDigit) },
                                label = { Text("من آية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = endDraft,
                                onValueChange = { endDraft = it.filter(Char::isDigit) },
                                label = { Text("إلى آية") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = startDraft.toIntOrNull()?.coerceIn(1, maxAyah) ?: 1
                        val e = endDraft.toIntOrNull()?.coerceIn(s, maxAyah) ?: maxAyah
                        onRepeatChange(selectedMode, s, e)
                        showRepeatDialog = false
                    },
                    modifier = Modifier.testTag("apply_repeat_button")
                ) {
                    Text("تطبيق")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepeatDialog = false }) { Text("إلغاء") }
            }
        )
    }

    // Playback Speed Dialog
    if (showSpeedDialog) {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("سرعة التلاوة") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speeds.forEach { speed ->
                        FilterChip(
                            selected = state.playback.playbackSpeed == speed,
                            onClick = {
                                onSpeedChange(speed)
                                showSpeedDialog = false
                            },
                            label = { Text("${speed}x") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("إغلاق") }
            }
        )
    }

    // Surah Picker Bottom Sheet
    if (showSurahPicker) {
        ModalBottomSheet(onDismissRequest = { showSurahPicker = false }) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("اختر السورة للاستماع", style = MaterialTheme.typography.titleLarge)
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
                                    onSelectSurah(surah.number)
                                    showSurahPicker = false
                                },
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

    // Offline Downloads Manager Sheet
    if (showDownloadsManager) {
        ModalBottomSheet(onDismissRequest = { showDownloadsManager = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("إدارة التحميلات الصوتية", style = MaterialTheme.typography.titleLarge)
                if (state.allDownloads.isEmpty()) {
                    Text(
                        text = "لا توجد سور محمّلة للاستماع أوفلاين حتى الآن.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = state.allDownloads,
                            key = { "${it.reciterId}_${it.surahNumber}" }
                        ) { dl ->
                            val reciterName = RecitersCatalog.findById(dl.reciterId).nameArabic
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "سورة ${dl.surahNameArabic}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "$reciterName • ${formatBytesReadable(dl.totalBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteDownload(dl.reciterId, dl.surahNumber) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_download_${dl.surahNumber}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "حذف التحميل",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahAudioControlsCard(
    surahName: String,
    playback: AudioPlaybackState,
    download: SurahAudioDownload?,
    isEstimatingSize: Boolean,
    downloadError: String?,
    onResumeSaved: () -> Unit,
    onRequestDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onDismissError: () -> Unit
) {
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
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "آخر موضع استماع",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "سورة ${playback.currentSurahName} • آية ${playback.currentAyahNumber}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                FilledTonalButton(
                    onClick = onResumeSaved,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("resume_audio_button")
                ) {
                    Text("استكمال")
                }
            }

            when {
                download?.status == DownloadStatus.DOWNLOADING -> {
                    val progress = if (download.totalAyahs > 0) {
                        download.downloadedAyahs.toFloat() / download.totalAyahs
                    } else 0f
                    val percent = (progress * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "جارٍ التحميل: ${download.downloadedAyahs} / ${download.totalAyahs} آية ($percent%)",
                                style = MaterialTheme.typography.labelMedium
                            )
                            TextButton(
                                onClick = onCancelDownload,
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("cancel_download_button")
                            ) {
                                Text("إلغاء التنزيل", color = MaterialTheme.colorScheme.error)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                download?.status == DownloadStatus.DOWNLOADED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = accentColor
                            )
                            Text(
                                text = "متاحة أوفلاين (${formatBytesReadable(download.totalBytes)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = accentColor
                            )
                        }
                        TextButton(
                            onClick = onDeleteDownload,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("حذف", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                else -> {
                    OutlinedButton(
                        onClick = onRequestDownload,
                        enabled = !isEstimatingSize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("download_surah_button")
                    ) {
                        if (isEstimatingSize) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("جارٍ حساب الحجم...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text("تحميل سورة $surahName أوفلاين (عرض الحجم أولًا)")
                        }
                    }
                }
            }

            if (downloadError != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = downloadError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError) { Text("إغلاق") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioAyahCard(
    ayah: Ayah,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit
) {
    val extended = LocalSihamExtendedColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audio_ayah_${ayah.surahNumber}_${ayah.ayahNumber}"),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) extended.selectedAyahSurface else MaterialTheme.colorScheme.surface,
        tonalElevation = if (isCurrent) 2.dp else 1.dp,
        shadowElevation = 1.dp,
        border = if (isCurrent) {
            BorderStroke(1.dp, extended.goldAccent.copy(alpha = 0.7f))
        } else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilledIconButton(
                onClick = onPlayClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("play_ayah_button_${ayah.ayahNumber}"),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "إيقاف الآية ${ayah.ayahNumber}" else "تشغيل الآية ${ayah.ayahNumber}"
                )
            }

            Text(
                text = ayah.textUthmani + formatAyahMarker(ayah.ayahNumber),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = AmiriQuranFontFamily,
                    fontSize = 21.sp,
                    lineHeight = 36.sp,
                    color = extended.readingInk
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun PersistentAudioPlayerBar(
    playback: AudioPlaybackState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onRetry: () -> Unit,
    onOpenRepeat: () -> Unit,
    onOpenSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reciter = remember(playback.reciterId) { RecitersCatalog.findById(playback.reciterId) }
    val extended = LocalSihamExtendedColors.current
    val accentColor = if (extended.isDarkSurface) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("persistent_audio_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (playback.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playback.errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("audio_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("إعادة")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${playback.currentSurahName} • آية ${playback.currentAyahNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    Text(
                        text = "${reciter.nameArabic} • ${playback.repeatMode.arabicLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenRepeat,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (playback.repeatMode == RepeatModeOption.SINGLE_AYAH) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "تكرار التلاوة",
                            tint = if (playback.repeatMode != RepeatModeOption.NONE) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    IconButton(
                        onClick = onOpenSpeed,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_speed_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "سرعة التشغيل (${playback.playbackSpeed}x)"
                        )
                    }

                    IconButton(
                        onClick = onPrev,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "الآية السابقة"
                        )
                    }

                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_play_pause_button")
                    ) {
                        if (playback.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playback.isPlaying) "إيقاف مؤقت" else "تشغيل"
                            )
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("audio_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "الآية التالية"
                        )
                    }
                }
            }
        }
    }
}

private fun formatBytesReadable(bytes: Long): String {
    if (bytes <= 0L) return "0 م.ب"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f م.ب", mb)
    } else {
        val kb = (bytes / 1024.0).coerceAtLeast(1.0)
        String.format(Locale.US, "%.0f ك.ب", kb)
    }
}
