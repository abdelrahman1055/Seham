package com.sihamalislam.quran.features.audio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.Reciter
import com.sihamalislam.quran.core.domain.model.RepeatModeOption
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.core.domain.model.SurahAudioDownload
import com.sihamalislam.quran.features.audio.data.QuranAudioDownloadManager
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.data.SurahSizeEstimate
import com.sihamalislam.quran.features.audio.player.AudioPlaybackState
import com.sihamalislam.quran.features.audio.player.QuranAudioController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingDownloadPrompt(
    val reciter: Reciter,
    val surah: Surah,
    val estimate: SurahSizeEstimate
)

data class AudioUiState(
    val integrityState: QuranIntegrityState = QuranIntegrityState.Loading,
    val selectedSurahNumber: Int = 1,
    val surahs: List<Surah> = emptyList(),
    val selectedSurah: Surah? = null,
    val ayahs: List<Ayah> = emptyList(),
    val playback: AudioPlaybackState = AudioPlaybackState(),
    val downloadsForReciter: Map<Int, SurahAudioDownload> = emptyMap(),
    val allDownloads: List<SurahAudioDownload> = emptyList(),
    val isEstimatingSize: Boolean = false,
    val pendingDownloadPrompt: PendingDownloadPrompt? = null,
    val downloadErrorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AudioViewModel(
    private val quranRepository: QuranRepository,
    private val audioController: QuranAudioController,
    private val downloadManager: QuranAudioDownloadManager
) : ViewModel() {

    private val selectedSurahFlow = MutableStateFlow(audioController.state.value.currentSurahNumber)
    private val isEstimatingSizeFlow = MutableStateFlow(false)
    private val pendingDownloadPromptFlow = MutableStateFlow<PendingDownloadPrompt?>(null)
    private val downloadErrorFlow = MutableStateFlow<String?>(null)

    private val ayahsFlow = selectedSurahFlow.flatMapLatest { surah ->
        quranRepository.observeAyahsForSurah(surah)
    }

    private val downloadsForCurrentReciterFlow = audioController.state.flatMapLatest { playback ->
        downloadManager.observeDownloadsForReciter(playback.reciterId)
    }

    val uiState: StateFlow<AudioUiState> = combine(
        quranRepository.integrityState,
        selectedSurahFlow,
        quranRepository.observeSurahs(),
        ayahsFlow,
        audioController.state,
        downloadsForCurrentReciterFlow,
        downloadManager.observeAllDownloads(),
        isEstimatingSizeFlow,
        pendingDownloadPromptFlow,
        downloadErrorFlow
    ) { values ->
        val integrity = values[0] as QuranIntegrityState
        val selectedSurahNum = values[1] as Int
        @Suppress("UNCHECKED_CAST")
        val surahs = values[2] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val ayahs = values[3] as List<Ayah>
        val playback = values[4] as AudioPlaybackState
        @Suppress("UNCHECKED_CAST")
        val reciterDownloads = values[5] as Map<Int, SurahAudioDownload>
        @Suppress("UNCHECKED_CAST")
        val allDownloads = values[6] as List<SurahAudioDownload>
        val isEstimating = values[7] as Boolean
        val pendingPrompt = values[8] as PendingDownloadPrompt?
        val downloadError = values[9] as String?

        AudioUiState(
            integrityState = integrity,
            selectedSurahNumber = selectedSurahNum,
            surahs = surahs,
            selectedSurah = surahs.firstOrNull { it.number == selectedSurahNum },
            ayahs = ayahs,
            playback = playback,
            downloadsForReciter = reciterDownloads,
            allDownloads = allDownloads,
            isEstimatingSize = isEstimating,
            pendingDownloadPrompt = pendingPrompt,
            downloadErrorMessage = downloadError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AudioUiState()
    )

    init {
        viewModelScope.launch {
            if (quranRepository.integrityState.value !is QuranIntegrityState.Verified) {
                quranRepository.initializeAndVerify()
            }
        }
    }

    fun selectSurah(surahNumber: Int) {
        selectedSurahFlow.value = surahNumber.coerceIn(1, 114)
    }

    fun selectReciter(reciterId: String) {
        audioController.selectReciter(reciterId)
    }

    fun playOrToggleAyah(ayah: Ayah) {
        val playback = uiState.value.playback
        if (playback.hasActiveSession &&
            playback.currentSurahNumber == ayah.surahNumber &&
            playback.currentAyahNumber == ayah.ayahNumber
        ) {
            audioController.togglePlayPause()
        } else {
            val surah = uiState.value.selectedSurah ?: return
            audioController.playAyah(surah, ayah.ayahNumber)
        }
    }

    fun togglePlayPause() = audioController.togglePlayPause()
    fun playNextAyah() = audioController.playNextAyah()
    fun playPreviousAyah() = audioController.playPreviousAyah()
    fun resumeSaved() = audioController.resumeSavedPosition()
    fun retryPlayback() = audioController.retryLastPlayback()
    fun setSpeed(speed: Float) = audioController.setPlaybackSpeed(speed)
    fun setRepeatConfig(mode: RepeatModeOption, startAyah: Int, endAyah: Int) =
        audioController.setRepeatConfig(mode, startAyah, endAyah)

    fun requestDownloadSizePrompt() {
        val surah = uiState.value.selectedSurah ?: return
        val reciter = RecitersCatalog.findById(uiState.value.playback.reciterId)
        downloadErrorFlow.value = null
        isEstimatingSizeFlow.value = true
        viewModelScope.launch {
            downloadManager.estimateSurahSize(reciter.id, surah)
                .onSuccess { estimate ->
                    pendingDownloadPromptFlow.value = PendingDownloadPrompt(reciter, surah, estimate)
                }
                .onFailure { err ->
                    downloadErrorFlow.value = err.message ?: "تعذّر حساب حجم السورة."
                }
            isEstimatingSizeFlow.value = false
        }
    }

    fun dismissDownloadPrompt() {
        pendingDownloadPromptFlow.value = null
    }

    fun confirmDownloadSurah() {
        val prompt = pendingDownloadPromptFlow.value ?: return
        pendingDownloadPromptFlow.value = null
        downloadErrorFlow.value = null
        viewModelScope.launch {
            downloadManager.downloadSurah(prompt.reciter.id, prompt.surah)
                .onFailure { err ->
                    downloadErrorFlow.value = err.message ?: "تعذّر تنزيل السورة. تحقق من الشبكة وحاول مجددًا."
                }
        }
    }

    fun cancelDownload(reciterId: String, surahNumber: Int) {
        viewModelScope.launch {
            downloadManager.cancelDownload(reciterId, surahNumber)
        }
    }

    fun deleteDownload(reciterId: String, surahNumber: Int) {
        viewModelScope.launch {
            downloadManager.deleteSurahDownload(reciterId, surahNumber)
        }
    }

    fun clearDownloadError() {
        downloadErrorFlow.value = null
    }

    fun retryIntegrityCheck() {
        viewModelScope.launch {
            quranRepository.initializeAndVerify(forceFullReverify = true)
        }
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val audioController: QuranAudioController,
        private val downloadManager: QuranAudioDownloadManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AudioViewModel(quranRepository, audioController, downloadManager) as T
        }
    }
}
