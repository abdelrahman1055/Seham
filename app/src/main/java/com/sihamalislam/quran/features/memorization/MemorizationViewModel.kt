package com.sihamalislam.quran.features.memorization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.AyahHideLevel
import com.sihamalislam.quran.core.domain.model.MemorizationDailyLog
import com.sihamalislam.quran.core.domain.model.MemorizationSegment
import com.sihamalislam.quran.core.domain.model.MemorizationSummary
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.Reciter
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.audio.data.AudioPreferencesRepository
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.player.QuranAudioController
import com.sihamalislam.quran.features.memorization.data.MemorizationRepository
import com.sihamalislam.quran.features.memorization.domain.SpacedRepetitionScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MemorizationTab {
    PLAN,
    PRACTICE,
    REVIEW
}

enum class TalqeenPhase {
    IDLE,
    PLAYING_AUDIO,
    FIRST_WORD_PROMPT,
    FULL_REVEAL,
    COMPLETED
}

data class TalqeenState(
    val isRunning: Boolean = false,
    val phase: TalqeenPhase = TalqeenPhase.IDLE,
    val currentAyahIndex: Int = 0,
    val currentRepetition: Int = 1,
    val totalRepetitions: Int = 3,
    val audioNotice: String? = null
)

data class MemorizationUiState(
    val integrityState: QuranIntegrityState = QuranIntegrityState.Loading,
    val selectedTab: MemorizationTab = MemorizationTab.PLAN,
    val surahs: List<Surah> = emptyList(),
    val selectedSurahNumber: Int = 1,
    val fromAyah: Int = 1,
    val toAyah: Int = 7,
    val repetitionCount: Int = 3,
    val hideLevel: AyahHideLevel = AyahHideLevel.FULL,
    val peekedAyahNumbers: Set<Int> = emptySet(),
    val activeSegment: MemorizationSegment? = null,
    val activeSegmentAyahs: List<Ayah> = emptyList(),
    val allSegments: List<MemorizationSegment> = emptyList(),
    val dueSegments: List<MemorizationSegment> = emptyList(),
    val summary: MemorizationSummary = MemorizationSummary(),
    val todayLog: MemorizationDailyLog? = null,
    val selectedReciter: Reciter = RecitersCatalog.reciters.first(),
    val talqeen: TalqeenState = TalqeenState(),
    val reviewFeedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MemorizationViewModel(
    private val quranRepository: QuranRepository,
    private val memorizationRepository: MemorizationRepository,
    private val audioPreferencesRepository: AudioPreferencesRepository,
    private val audioController: QuranAudioController
) : ViewModel() {

    private data class DraftSelection(
        val selectedTab: MemorizationTab = MemorizationTab.PLAN,
        val surahNumber: Int = 1,
        val fromAyah: Int = 1,
        val toAyah: Int = 7,
        val repetitionCount: Int = 3,
        val hideLevel: AyahHideLevel = AyahHideLevel.FULL,
        val peekedAyahNumbers: Set<Int> = emptySet(),
        val activeSegmentId: Long? = null,
        val reviewFeedback: String? = null
    )

    private val draftFlow = MutableStateFlow(DraftSelection())
    private val talqeenStateFlow = MutableStateFlow(TalqeenState())
    private var talqeenJob: Job? = null
    private var advanceStepSignal = false

    private val previewAyahsFlow = draftFlow.flatMapLatest { draft ->
        quranRepository.observeAyahsForSurah(draft.surahNumber)
    }

    val uiState: StateFlow<MemorizationUiState> = combine(
        quranRepository.integrityState,
        quranRepository.observeSurahs(),
        previewAyahsFlow,
        memorizationRepository.observeAllSegments(),
        memorizationRepository.observeDailyLogs(),
        audioPreferencesRepository.preferences,
        draftFlow,
        talqeenStateFlow
    ) { values ->
        val integrity = values[0] as QuranIntegrityState
        @Suppress("UNCHECKED_CAST")
        val surahs = values[1] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val surahAyahs = values[2] as List<Ayah>
        @Suppress("UNCHECKED_CAST")
        val allSegments = values[3] as List<MemorizationSegment>
        @Suppress("UNCHECKED_CAST")
        val logs = values[4] as List<MemorizationDailyLog>
        val audioPrefs = values[5] as com.sihamalislam.quran.features.audio.data.AudioPreferences
        val draft = values[6] as DraftSelection
        val talqeen = values[7] as TalqeenState

        // The segments are already observed above, so the summary is derived from that same
        // list instead of querying the same table a second time.
        val summary = memorizationRepository.summarizeSegments(
            segments = allSegments,
            nowMillis = System.currentTimeMillis()
        )

        val activeSeg = allSegments.firstOrNull { it.id == draft.activeSegmentId }
        val activeRangeStart = activeSeg?.startAyah ?: draft.fromAyah
        val activeRangeEnd = activeSeg?.endAyah ?: draft.toAyah
        val activeSurahNumber = activeSeg?.surahNumber ?: draft.surahNumber

        val displayAyahs = if (activeSurahNumber == draft.surahNumber) {
            surahAyahs.filter { it.ayahNumber in activeRangeStart..activeRangeEnd }
        } else {
            emptyList()
        }

        val endOfToday = SpacedRepetitionScheduler.endOfTodayMillis()
        val dueSegments = allSegments.filter { it.isMemorized && it.nextReviewAtMillis <= endOfToday }
        val todayEpochDay = SpacedRepetitionScheduler.epochDay()
        val todayLog = logs.firstOrNull { it.dateEpochDay == todayEpochDay }

        MemorizationUiState(
            integrityState = integrity,
            selectedTab = draft.selectedTab,
            surahs = surahs,
            selectedSurahNumber = draft.surahNumber,
            fromAyah = draft.fromAyah,
            toAyah = draft.toAyah,
            repetitionCount = draft.repetitionCount,
            hideLevel = draft.hideLevel,
            peekedAyahNumbers = draft.peekedAyahNumbers,
            activeSegment = activeSeg,
            activeSegmentAyahs = displayAyahs,
            allSegments = allSegments,
            dueSegments = dueSegments,
            summary = summary,
            todayLog = todayLog,
            selectedReciter = RecitersCatalog.findById(audioPrefs.reciterId),
            talqeen = talqeen,
            reviewFeedbackMessage = draft.reviewFeedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MemorizationUiState()
    )

    init {
        viewModelScope.launch {
            if (quranRepository.integrityState.value !is QuranIntegrityState.Verified) {
                quranRepository.initializeAndVerify()
            }
        }
    }

    fun selectTab(tab: MemorizationTab) {
        draftFlow.update { it.copy(selectedTab = tab, reviewFeedback = null) }
    }

    fun selectSurah(surah: Surah) {
        stopTalqeen()
        val defaultEnd = surah.ayahCount.coerceAtMost(7)
        draftFlow.update {
            it.copy(
                surahNumber = surah.number,
                fromAyah = 1,
                toAyah = defaultEnd,
                activeSegmentId = null,
                peekedAyahNumbers = emptySet()
            )
        }
    }

    fun updateAyahRange(from: Int, to: Int) {
        val maxAyah = uiState.value.surahs
            .firstOrNull { it.number == uiState.value.selectedSurahNumber }
            ?.ayahCount ?: 286
        val safeFrom = from.coerceIn(1, maxAyah)
        val safeTo = to.coerceIn(safeFrom, maxAyah)
        draftFlow.update {
            it.copy(
                fromAyah = safeFrom,
                toAyah = safeTo,
                activeSegmentId = null,
                peekedAyahNumbers = emptySet()
            )
        }
    }

    fun selectRepetitionCount(count: Int) {
        if (count in listOf(3, 5, 7)) {
            draftFlow.update { it.copy(repetitionCount = count) }
        }
    }

    fun setHideLevel(level: AyahHideLevel) {
        draftFlow.update { it.copy(hideLevel = level, peekedAyahNumbers = emptySet()) }
    }

    fun togglePeekAyah(ayahNumber: Int) {
        draftFlow.update { draft ->
            val next = if (ayahNumber in draft.peekedAyahNumbers) {
                draft.peekedAyahNumbers - ayahNumber
            } else {
                draft.peekedAyahNumbers + ayahNumber
            }
            draft.copy(peekedAyahNumbers = next)
        }
    }

    fun createSegmentAndOpenTalqeen(startImmediately: Boolean) {
        val state = uiState.value
        val surah = state.surahs.firstOrNull { it.number == state.selectedSurahNumber } ?: return
        viewModelScope.launch {
            val newId = memorizationRepository.createSegment(
                surahNumber = surah.number,
                surahNameArabic = surah.nameArabic,
                startAyah = state.fromAyah,
                endAyah = state.toAyah,
                repetitionCount = state.repetitionCount
            )
            draftFlow.update {
                it.copy(
                    activeSegmentId = newId,
                    selectedTab = if (startImmediately) MemorizationTab.PRACTICE else MemorizationTab.REVIEW,
                    peekedAyahNumbers = emptySet(),
                    reviewFeedback = null
                )
            }
            if (startImmediately) {
                val ayahs = quranRepository.getAyahsForSurahOnce(surah.number)
                    .filter { it.ayahNumber in state.fromAyah..state.toAyah }
                launchTalqeenSession(
                    surah = surah,
                    ayahs = ayahs,
                    repetitionsPerAyah = state.repetitionCount
                )
            }
        }
    }

    fun openSegmentInPractice(segment: MemorizationSegment, startTalqeen: Boolean = false) {
        stopTalqeen()
        draftFlow.update {
            it.copy(
                surahNumber = segment.surahNumber,
                fromAyah = segment.startAyah,
                toAyah = segment.endAyah,
                repetitionCount = segment.repetitionCount,
                activeSegmentId = segment.id,
                selectedTab = MemorizationTab.PRACTICE,
                peekedAyahNumbers = emptySet(),
                hideLevel = if (startTalqeen) AyahHideLevel.FULL else AyahHideLevel.FIRST_WORD_ONLY
            )
        }
        if (startTalqeen) {
            viewModelScope.launch {
                val surah = quranRepository.getSurah(segment.surahNumber) ?: return@launch
                val ayahs = quranRepository.getAyahsForSurahOnce(segment.surahNumber)
                    .filter { it.ayahNumber in segment.startAyah..segment.endAyah }
                launchTalqeenSession(surah, ayahs, segment.repetitionCount)
            }
        }
    }

    fun startTalqeenForCurrentSelection() {
        val state = uiState.value
        val surah = state.surahs.firstOrNull { it.number == state.selectedSurahNumber } ?: return
        val ayahs = state.activeSegmentAyahs
        if (ayahs.isEmpty()) return
        val reps = state.activeSegment?.repetitionCount ?: state.repetitionCount
        launchTalqeenSession(surah, ayahs, reps)
    }

    private fun launchTalqeenSession(
        surah: Surah,
        ayahs: List<Ayah>,
        repetitionsPerAyah: Int
    ) {
        talqeenJob?.cancel()
        if (ayahs.isEmpty()) return

        talqeenJob = viewModelScope.launch {
            for ((ayahIdx, ayah) in ayahs.withIndex()) {
                for (rep in 1..repetitionsPerAyah) {
                    // Phase 1: Play audio with selected reciter from Audio settings
                    talqeenStateFlow.value = TalqeenState(
                        isRunning = true,
                        phase = TalqeenPhase.PLAYING_AUDIO,
                        currentAyahIndex = ayahIdx,
                        currentRepetition = rep,
                        totalRepetitions = repetitionsPerAyah,
                        audioNotice = null
                    )
                    draftFlow.update { it.copy(hideLevel = AyahHideLevel.FULL, peekedAyahNumbers = emptySet()) }

                    val audioResult = audioController.playSingleAyahForTalqeen(surah, ayah.ayahNumber)
                    if (audioResult is QuranAudioController.TalqeenAudioResult.OfflineOrUnavailable) {
                        talqeenStateFlow.update { it.copy(audioNotice = audioResult.message) }
                        waitOrStep(2200L)
                    }

                    // Phase 2: Hide ayah showing only the first word
                    talqeenStateFlow.update {
                        it.copy(phase = TalqeenPhase.FIRST_WORD_PROMPT)
                    }
                    draftFlow.update { it.copy(hideLevel = AyahHideLevel.FIRST_WORD_ONLY) }
                    waitOrStep(2800L)

                    // Phase 3: Reveal full ayah
                    talqeenStateFlow.update {
                        it.copy(phase = TalqeenPhase.FULL_REVEAL)
                    }
                    draftFlow.update { it.copy(hideLevel = AyahHideLevel.FULL) }
                    memorizationRepository.recordTalqeenRepetition(1)
                    waitOrStep(2200L)
                }
            }

            talqeenStateFlow.value = TalqeenState(
                isRunning = false,
                phase = TalqeenPhase.COMPLETED,
                currentAyahIndex = ayahs.lastIndex,
                currentRepetition = repetitionsPerAyah,
                totalRepetitions = repetitionsPerAyah
            )
        }
    }

    private suspend fun waitOrStep(durationMs: Long) {
        advanceStepSignal = false
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < durationMs && !advanceStepSignal) {
            delay(100L)
        }
        advanceStepSignal = false
    }

    fun advanceTalqeenStep() {
        advanceStepSignal = true
    }

    fun stopTalqeen() {
        talqeenJob?.cancel()
        talqeenJob = null
        audioController.pausePlayback()
        talqeenStateFlow.value = TalqeenState()
    }

    fun markActiveSegmentMemorized() {
        viewModelScope.launch {
            val active = uiState.value.activeSegment
            val segmentId = active?.id ?: run {
                val state = uiState.value
                val surah = state.surahs.firstOrNull { it.number == state.selectedSurahNumber } ?: return@launch
                val created = memorizationRepository.createSegment(
                    surahNumber = surah.number,
                    surahNameArabic = surah.nameArabic,
                    startAyah = state.fromAyah,
                    endAyah = state.toAyah,
                    repetitionCount = state.repetitionCount
                )
                draftFlow.update { it.copy(activeSegmentId = created) }
                created
            }
            memorizationRepository.markSegmentMemorized(segmentId)
            stopTalqeen()
            draftFlow.update {
                it.copy(
                    selectedTab = MemorizationTab.REVIEW,
                    reviewFeedback = "تم تسجيل المقطع محفوظ وجدولة المراجعة بعد يوم واحد."
                )
            }
        }
    }

    fun submitReview(segmentId: Long, isCorrect: Boolean) {
        viewModelScope.launch {
            val updated = memorizationRepository.submitReviewAnswer(segmentId, isCorrect)
            if (updated != null) {
                val days = SpacedRepetitionScheduler.intervalDaysForLevel(updated.srsLevel)
                val msg = if (isCorrect) {
                    "أحسنت! المراجعة الجاية بعد $days يوم/أيام."
                } else {
                    "تم تنزيل مستوى المراجعة لتثبيت الحفظ — المراجعة الجاية بعد $days يوم/أيام."
                }
                draftFlow.update { it.copy(reviewFeedback = msg) }
            }
        }
    }

    fun deleteSegment(segmentId: Long) {
        viewModelScope.launch {
            memorizationRepository.deleteSegment(segmentId)
            if (draftFlow.value.activeSegmentId == segmentId) {
                draftFlow.update { it.copy(activeSegmentId = null) }
            }
        }
    }

    fun retryIntegrityCheck() {
        viewModelScope.launch {
            quranRepository.initializeAndVerify(forceFullReverify = true)
        }
    }

    override fun onCleared() {
        stopTalqeen()
        super.onCleared()
    }

    class Factory(
        private val quranRepository: QuranRepository,
        private val memorizationRepository: MemorizationRepository,
        private val audioPreferencesRepository: AudioPreferencesRepository,
        private val audioController: QuranAudioController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MemorizationViewModel(
                quranRepository = quranRepository,
                memorizationRepository = memorizationRepository,
                audioPreferencesRepository = audioPreferencesRepository,
                audioController = audioController
            ) as T
        }
    }
}
