package com.sihamalislam.quran.features.audio.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.domain.model.RepeatModeOption
import com.sihamalislam.quran.core.domain.model.Surah
import com.sihamalislam.quran.features.audio.data.AudioPreferencesRepository
import com.sihamalislam.quran.features.audio.data.QuranAudioDownloadManager
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.service.QuranAudioService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveSession: Boolean = false,
    val hasReaderSession: Boolean = false,
    val currentSurahNumber: Int = 1,
    val currentSurahName: String = "الفاتحة",
    val currentAyahNumber: Int = 1,
    val currentAyahCount: Int = 7,
    val reciterId: String = RecitersCatalog.reciters.first().id,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.NONE,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 7,
    val errorMessage: String? = null,
    val readerActiveSurahNumber: Int? = null,
    val readerActiveAyahNumber: Int? = null,
    val readerPausedSurahNumber: Int? = null,
    val readerPausedAyahNumber: Int? = null,
    val readerRepeatSingleAyah: Boolean = false
)

class QuranAudioController(
    private val context: Context,
    private val quranRepository: QuranRepository,
    private val audioPreferencesRepository: AudioPreferencesRepository,
    private val downloadManager: QuranAudioDownloadManager,
    private val readingPreferencesRepository: ReadingPreferencesRepository? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()
    private var controller: Player? = null

    @androidx.annotation.VisibleForTesting
    internal var testPlayerProvider: (() -> Player)? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        scope.launch {
            val prefs = audioPreferencesRepository.preferences.first()
            val surah = quranRepository.getSurah(prefs.lastSurahNumber)
            _state.update {
                it.copy(
                    currentSurahNumber = prefs.lastSurahNumber,
                    currentSurahName = surah?.nameArabic ?: "الفاتحة",
                    currentAyahNumber = prefs.lastAyahNumber,
                    currentAyahCount = surah?.ayahCount ?: 7,
                    reciterId = prefs.reciterId,
                    playbackSpeed = prefs.playbackSpeed,
                    repeatMode = prefs.repeatMode,
                    rangeStartAyah = prefs.rangeStartAyah,
                    rangeEndAyah = prefs.rangeEndAyah,
                    readerPausedSurahNumber = if (prefs.hasSavedListeningPosition) prefs.lastSurahNumber else null,
                    readerPausedAyahNumber = if (prefs.hasSavedListeningPosition) prefs.lastAyahNumber else null
                )
            }
        }
    }

    fun playAyah(surah: Surah, ayahNumber: Int) {
        scope.launch {
            val current = _state.value
            val clampedAyah = ayahNumber.coerceIn(1, surah.ayahCount)
            val canPlayOffline = isAyahAvailableOffline(current.reciterId, surah.number, clampedAyah)

            if (!canPlayOffline && !downloadManager.isNetworkAvailable()) {
                _state.update {
                    it.copy(
                        currentSurahNumber = surah.number,
                        currentSurahName = surah.nameArabic,
                        currentAyahNumber = clampedAyah,
                        currentAyahCount = surah.ayahCount,
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = OFFLINE_RECITATION_MESSAGE
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    hasActiveSession = true,
                    hasReaderSession = false,
                    currentSurahNumber = surah.number,
                    currentSurahName = surah.nameArabic,
                    currentAyahNumber = clampedAyah,
                    currentAyahCount = surah.ayahCount,
                    isBuffering = true,
                    errorMessage = null,
                    readerActiveSurahNumber = null,
                    readerActiveAyahNumber = null,
                    readerPausedSurahNumber = null,
                    readerPausedAyahNumber = null,
                    readerRepeatSingleAyah = false
                )
            }

            runCatching {
                val player = ensureController()
                val items = buildQueueItems(
                    surah = surah,
                    reciterId = current.reciterId,
                    repeatMode = current.repeatMode,
                    rangeStart = current.rangeStartAyah,
                    rangeEnd = current.rangeEndAyah,
                    isReaderPlayback = false
                )
                val startIndex = items.indexOfFirst {
                    it.mediaMetadata.extras?.getInt(EXTRA_AYAH) == clampedAyah
                }.coerceAtLeast(0)

                player.setMediaItems(items, startIndex, 0L)
                applyRepeatModeToPlayer(player, current.repeatMode)
                player.setPlaybackSpeed(current.playbackSpeed)
                player.prepare()
                player.play()
                audioPreferencesRepository.saveListeningPosition(surah.number, clampedAyah, 0L)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "تعذّر تشغيل التلاوة: ${err.localizedMessage ?: "خطأ غير متوقع"}"
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        scope.launch {
            val current = _state.value
            val player = controller
            if (player != null && player.mediaItemCount > 0) {
                if (player.isPlaying) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_IDLE) {
                        val surah = quranRepository.getSurah(current.currentSurahNumber)
                        if (surah != null) playAyah(surah, current.currentAyahNumber)
                    } else {
                        player.play()
                    }
                }
            } else {
                val surah = quranRepository.getSurah(current.currentSurahNumber)
                if (surah != null) {
                    playAyah(surah, current.currentAyahNumber)
                }
            }
        }
    }

    fun resumeSavedPosition() {
        scope.launch {
            val prefs = audioPreferencesRepository.preferences.first()
            val surah = quranRepository.getSurah(prefs.lastSurahNumber) ?: return@launch
            playAyah(surah, prefs.lastAyahNumber)
        }
    }

    fun playNextAyah() {
        scope.launch {
            val player = controller
            if (player != null && player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.play()
            } else {
                val cur = _state.value
                val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
                if (cur.currentAyahNumber < surah.ayahCount) {
                    playAyah(surah, cur.currentAyahNumber + 1)
                }
            }
        }
    }

    fun playPreviousAyah() {
        scope.launch {
            val player = controller
            if (player != null && player.hasPreviousMediaItem()) {
                player.seekToPreviousMediaItem()
                player.play()
            } else {
                val cur = _state.value
                val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
                if (cur.currentAyahNumber > 1) {
                    playAyah(surah, cur.currentAyahNumber - 1)
                }
            }
        }
    }

    fun retryLastPlayback() {
        scope.launch {
            val cur = _state.value
            val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
            if (cur.hasReaderSession) {
                playReaderSurahFromAyah(surah, cur.currentAyahNumber)
            } else {
                playAyah(surah, cur.currentAyahNumber)
            }
        }
    }

    fun selectReciter(reciterId: String) {
        scope.launch {
            audioPreferencesRepository.saveReciter(reciterId)
            val cur = _state.value
            val wasPlaying = cur.isPlaying || cur.isBuffering
            _state.update { it.copy(reciterId = reciterId, errorMessage = null) }
            if (wasPlaying) {
                val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
                if (cur.hasReaderSession) {
                    playReaderSurahFromAyah(surah, cur.currentAyahNumber)
                } else {
                    playAyah(surah, cur.currentAyahNumber)
                }
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        scope.launch {
            val clamped = speed.coerceIn(0.5f, 2.0f)
            audioPreferencesRepository.savePlaybackSpeed(clamped)
            _state.update { it.copy(playbackSpeed = clamped) }
            controller?.setPlaybackSpeed(clamped)
        }
    }

    fun setRepeatConfig(mode: RepeatModeOption, startAyah: Int, endAyah: Int) {
        scope.launch {
            val cur = _state.value
            val safeStart = startAyah.coerceIn(1, cur.currentAyahCount)
            val safeEnd = endAyah.coerceIn(safeStart, cur.currentAyahCount)
            audioPreferencesRepository.saveRepeatConfig(mode, safeStart, safeEnd)
            _state.update {
                it.copy(
                    repeatMode = mode,
                    rangeStartAyah = safeStart,
                    rangeEndAyah = safeEnd
                )
            }
            if (cur.hasActiveSession && !cur.hasReaderSession) {
                val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
                val targetAyah = if (mode == RepeatModeOption.AYAH_RANGE &&
                    cur.currentAyahNumber !in safeStart..safeEnd
                ) {
                    safeStart
                } else {
                    cur.currentAyahNumber
                }
                if (cur.isPlaying) {
                    playAyah(surah, targetAyah)
                } else {
                    controller?.let { applyRepeatModeToPlayer(it, mode) }
                }
            }
        }
    }

    sealed interface TalqeenAudioResult {
        data object Completed : TalqeenAudioResult
        data class OfflineOrUnavailable(val message: String) : TalqeenAudioResult
        data object Cancelled : TalqeenAudioResult
    }

    suspend fun playSingleAyahForTalqeen(surah: Surah, ayahNumber: Int): TalqeenAudioResult {
        val clampedAyah = ayahNumber.coerceIn(1, surah.ayahCount)
        _state.update {
            it.copy(
                hasReaderSession = false,
                readerActiveSurahNumber = null,
                readerActiveAyahNumber = null,
                readerPausedSurahNumber = null,
                readerPausedAyahNumber = null,
                readerRepeatSingleAyah = false
            )
        }
        controller?.let {
            it.pause()
            it.stop()
            it.clearMediaItems()
        }
        val prefs = audioPreferencesRepository.preferences.first()
        val reciterId = prefs.reciterId
        val localFile = downloadManager.getLocalAyahFileIfExists(
            reciterId = reciterId,
            surahNumber = surah.number,
            ayahNumber = clampedAyah
        )
        val url = RecitersCatalog.buildAyahUrl(reciterId, surah.number, clampedAyah)
        val isCached = QuranAudioCache.isUrlCached(context, url)
        if (localFile == null && !isCached && !downloadManager.isNetworkAvailable()) {
            return TalqeenAudioResult.OfflineOrUnavailable(OFFLINE_RECITATION_MESSAGE)
        }

        val uri = if (localFile != null) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(url)
        }
        val reciter = RecitersCatalog.findById(reciterId)
        val extras = Bundle().apply {
            putInt(EXTRA_SURAH, surah.number)
            putString(EXTRA_SURAH_NAME, surah.nameArabic)
            putInt(EXTRA_AYAH_COUNT, surah.ayahCount)
            putInt(EXTRA_AYAH, clampedAyah)
            putBoolean(EXTRA_IS_READER_PLAYBACK, false)
        }
        val singleItem = MediaItem.Builder()
            .setMediaId("talqeen:${reciterId}:${surah.number}:$clampedAyah")
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("تلقين سورة ${surah.nameArabic} • الآية $clampedAyah")
                    .setArtist(reciter.nameArabic)
                    .setAlbumTitle("سهام الإسلام")
                    .setExtras(extras)
                    .build()
            )
            .build()

        return runCatching {
            val player = ensureController()
            suspendCancellableCoroutine { cont ->
                val talqeenListener = object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED && cont.isActive) {
                            player.removeListener(this)
                            cont.resume(TalqeenAudioResult.Completed)
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        if (cont.isActive) {
                            player.removeListener(this)
                            cont.resume(
                                TalqeenAudioResult.OfflineOrUnavailable(
                                    if (!downloadManager.isNetworkAvailable()) {
                                        OFFLINE_RECITATION_MESSAGE
                                    } else {
                                        "تعذّر تشغيل التلاوة حاليًا."
                                    }
                                )
                            )
                        }
                    }
                }
                player.addListener(talqeenListener)
                cont.invokeOnCancellation {
                    player.removeListener(talqeenListener)
                    player.pause()
                }
                player.repeatMode = Player.REPEAT_MODE_OFF
                player.setPlaybackSpeed(prefs.playbackSpeed)
                player.setMediaItems(listOf(singleItem), 0, 0L)
                player.prepare()
                player.play()
            }
        }.getOrElse {
            TalqeenAudioResult.OfflineOrUnavailable("تعذّر تشغيل التلاوة حاليًا.")
        }
    }

    fun pausePlayback() {
        controller?.pause()
    }

    fun playReaderSurahFromAyah(surah: Surah, startAyahNumber: Int) {
        scope.launch {
            val clampedAyah = startAyahNumber.coerceIn(1, surah.ayahCount)
            val prefs = audioPreferencesRepository.preferences.first()
            val reciterId = prefs.reciterId
            val speed = prefs.playbackSpeed

            if (!isAyahAvailableOffline(reciterId, surah.number, clampedAyah) &&
                !downloadManager.isNetworkAvailable()
            ) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        readerActiveSurahNumber = null,
                        readerActiveAyahNumber = null,
                        errorMessage = OFFLINE_RECITATION_MESSAGE
                    )
                }
                return@launch
            }

            // Stop any other active playback before starting continuous surah recitation
            controller?.let {
                it.pause()
                it.stop()
                it.clearMediaItems()
            }

            _state.update {
                it.copy(
                    hasActiveSession = true,
                    hasReaderSession = true,
                    currentSurahNumber = surah.number,
                    currentSurahName = surah.nameArabic,
                    currentAyahNumber = clampedAyah,
                    currentAyahCount = surah.ayahCount,
                    reciterId = reciterId,
                    playbackSpeed = speed,
                    isBuffering = true,
                    isPlaying = false,
                    errorMessage = null,
                    readerActiveSurahNumber = surah.number,
                    readerActiveAyahNumber = clampedAyah,
                    readerPausedSurahNumber = surah.number,
                    readerPausedAyahNumber = clampedAyah
                )
            }

            runCatching {
                val player = ensureController()
                val queue = buildQueueItems(
                    surah = surah,
                    reciterId = reciterId,
                    repeatMode = RepeatModeOption.NONE,
                    rangeStart = 1,
                    rangeEnd = surah.ayahCount,
                    isReaderPlayback = true
                )
                val startIndex = (clampedAyah - 1).coerceIn(0, queue.lastIndex)

                player.setMediaItems(queue, startIndex, 0L)
                player.repeatMode = if (_state.value.readerRepeatSingleAyah) {
                    Player.REPEAT_MODE_ONE
                } else {
                    Player.REPEAT_MODE_OFF
                }
                player.setPlaybackSpeed(speed)
                player.prepare()
                player.play()
                audioPreferencesRepository.saveListeningPosition(surah.number, clampedAyah, 0L)
                readingPreferencesRepository?.saveReadingPosition(surah.number, clampedAyah, 0)
            }.onFailure { err ->
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        readerActiveSurahNumber = null,
                        readerActiveAyahNumber = null,
                        errorMessage = if (!downloadManager.isNetworkAvailable()) {
                            OFFLINE_RECITATION_MESSAGE
                        } else {
                            "تعذّر تشغيل التلاوة: ${err.localizedMessage ?: "خطأ غير متوقع"}"
                        }
                    )
                }
            }
        }
    }

    fun pauseReaderPlayback() {
        controller?.pause()
        val pausedPos = controller?.currentPosition ?: 0L
        var pausedSurah = 1
        var pausedAyah = 1
        _state.update { cur ->
            pausedSurah = cur.readerPausedSurahNumber ?: cur.currentSurahNumber
            pausedAyah = cur.readerPausedAyahNumber ?: cur.currentAyahNumber
            cur.copy(
                isPlaying = false,
                isBuffering = false,
                readerActiveSurahNumber = null,
                readerActiveAyahNumber = null,
                readerPausedSurahNumber = pausedSurah,
                readerPausedAyahNumber = pausedAyah
            )
        }
        scope.launch {
            audioPreferencesRepository.saveListeningPosition(pausedSurah, pausedAyah, pausedPos)
            readingPreferencesRepository?.saveReadingPosition(pausedSurah, pausedAyah, 0)
        }
    }

    fun resumeReaderPlayback() {
        scope.launch {
            val cur = _state.value
            val surahNum = cur.readerPausedSurahNumber ?: cur.currentSurahNumber
            val ayahNum = cur.readerPausedAyahNumber ?: cur.currentAyahNumber
            val reciterId = cur.reciterId

            if (!isAyahAvailableOffline(reciterId, surahNum, ayahNum) &&
                !downloadManager.isNetworkAvailable()
            ) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        readerActiveSurahNumber = null,
                        readerActiveAyahNumber = null,
                        errorMessage = OFFLINE_RECITATION_MESSAGE
                    )
                }
                return@launch
            }

            val player = controller
            val isSameQueueReady = player != null &&
                player.mediaItemCount > 0 &&
                player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED &&
                cur.currentSurahNumber == surahNum

            if (isSameQueueReady && player != null) {
                _state.update {
                    it.copy(
                        hasActiveSession = true,
                        hasReaderSession = true,
                        isBuffering = player.playbackState == Player.STATE_BUFFERING,
                        isPlaying = player.playbackState == Player.STATE_READY,
                        errorMessage = null,
                        readerActiveSurahNumber = surahNum,
                        readerActiveAyahNumber = ayahNum,
                        readerPausedSurahNumber = surahNum,
                        readerPausedAyahNumber = ayahNum
                    )
                }
                player.play()
            } else {
                val surah = quranRepository.getSurah(surahNum) ?: return@launch
                playReaderSurahFromAyah(surah, ayahNum)
            }
        }
    }

    fun toggleReaderSingleAyahPlayPause() {
        val cur = _state.value
        if (cur.isPlaying || cur.isBuffering) {
            pauseReaderPlayback()
        } else {
            resumeReaderPlayback()
        }
    }

    fun toggleReaderSingleAyahRepeat() {
        val nextRepeat = !_state.value.readerRepeatSingleAyah
        _state.update { it.copy(readerRepeatSingleAyah = nextRepeat) }
        if (_state.value.hasReaderSession) {
            controller?.repeatMode = if (nextRepeat) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
        }
    }

    fun playNextReaderAyah() {
        scope.launch {
            val cur = _state.value
            val surahNum = cur.readerActiveSurahNumber
                ?: cur.readerPausedSurahNumber
                ?: cur.currentSurahNumber
            val ayahNum = cur.readerActiveAyahNumber
                ?: cur.readerPausedAyahNumber
                ?: cur.currentAyahNumber
            val surah = quranRepository.getSurah(surahNum) ?: return@launch
            if (ayahNum < surah.ayahCount) {
                val nextAyah = ayahNum + 1
                if (!isAyahAvailableOffline(cur.reciterId, surahNum, nextAyah) &&
                    !downloadManager.isNetworkAvailable()
                ) {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            readerActiveSurahNumber = null,
                            readerActiveAyahNumber = null,
                            errorMessage = OFFLINE_RECITATION_MESSAGE
                        )
                    }
                    return@launch
                }

                val player = controller
                if (player != null &&
                    player.mediaItemCount == surah.ayahCount &&
                    player.hasNextMediaItem() &&
                    cur.currentSurahNumber == surahNum
                ) {
                    _state.update {
                        it.copy(
                            hasActiveSession = true,
                            hasReaderSession = true,
                            currentAyahNumber = nextAyah,
                            isBuffering = true,
                            errorMessage = null,
                            readerActiveSurahNumber = surahNum,
                            readerActiveAyahNumber = nextAyah,
                            readerPausedSurahNumber = surahNum,
                            readerPausedAyahNumber = nextAyah
                        )
                    }
                    player.seekToNextMediaItem()
                    player.play()
                } else {
                    playReaderSurahFromAyah(surah, nextAyah)
                }
            }
        }
    }

    fun playPreviousReaderAyah() {
        scope.launch {
            val cur = _state.value
            val surahNum = cur.readerActiveSurahNumber
                ?: cur.readerPausedSurahNumber
                ?: cur.currentSurahNumber
            val ayahNum = cur.readerActiveAyahNumber
                ?: cur.readerPausedAyahNumber
                ?: cur.currentAyahNumber
            val surah = quranRepository.getSurah(surahNum) ?: return@launch
            if (ayahNum > 1) {
                val prevAyah = ayahNum - 1
                if (!isAyahAvailableOffline(cur.reciterId, surahNum, prevAyah) &&
                    !downloadManager.isNetworkAvailable()
                ) {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            readerActiveSurahNumber = null,
                            readerActiveAyahNumber = null,
                            errorMessage = OFFLINE_RECITATION_MESSAGE
                        )
                    }
                    return@launch
                }

                val player = controller
                if (player != null &&
                    player.mediaItemCount == surah.ayahCount &&
                    player.hasPreviousMediaItem() &&
                    cur.currentSurahNumber == surahNum
                ) {
                    _state.update {
                        it.copy(
                            hasActiveSession = true,
                            hasReaderSession = true,
                            currentAyahNumber = prevAyah,
                            isBuffering = true,
                            errorMessage = null,
                            readerActiveSurahNumber = surahNum,
                            readerActiveAyahNumber = prevAyah,
                            readerPausedSurahNumber = surahNum,
                            readerPausedAyahNumber = prevAyah
                        )
                    }
                    player.seekToPreviousMediaItem()
                    player.play()
                } else {
                    playReaderSurahFromAyah(surah, prevAyah)
                }
            }
        }
    }

    fun dismissReaderPlayback() {
        if (_state.value.hasReaderSession) {
            controller?.pause()
            controller?.stop()
            controller?.clearMediaItems()
        }
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                hasReaderSession = false,
                errorMessage = null,
                readerActiveSurahNumber = null,
                readerActiveAyahNumber = null,
                readerPausedSurahNumber = null,
                readerPausedAyahNumber = null
            )
        }
    }

    fun clearErrorMessage() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun isAyahAvailableOffline(reciterId: String, surahNumber: Int, ayahNumber: Int): Boolean {
        val localFile = downloadManager.getLocalAyahFileIfExists(reciterId, surahNumber, ayahNumber)
        if (localFile != null) return true
        val url = RecitersCatalog.buildAyahUrl(reciterId, surahNumber, ayahNumber)
        return QuranAudioCache.isUrlCached(context, url)
    }

    private fun buildQueueItems(
        surah: Surah,
        reciterId: String,
        repeatMode: RepeatModeOption,
        rangeStart: Int,
        rangeEnd: Int,
        isReaderPlayback: Boolean
    ): List<MediaItem> {
        val reciter = RecitersCatalog.findById(reciterId)
        val range = if (repeatMode == RepeatModeOption.AYAH_RANGE) {
            val s = rangeStart.coerceIn(1, surah.ayahCount)
            val e = rangeEnd.coerceIn(s, surah.ayahCount)
            s..e
        } else {
            1..surah.ayahCount
        }

        return range.map { ayahNum ->
            val localFile = downloadManager.getLocalAyahFileIfExists(reciterId, surah.number, ayahNum)
            val uri = if (localFile != null) {
                Uri.fromFile(localFile)
            } else {
                Uri.parse(RecitersCatalog.buildAyahUrl(reciterId, surah.number, ayahNum))
            }

            val extras = Bundle().apply {
                putInt(EXTRA_SURAH, surah.number)
                putString(EXTRA_SURAH_NAME, surah.nameArabic)
                putInt(EXTRA_AYAH_COUNT, surah.ayahCount)
                putInt(EXTRA_AYAH, ayahNum)
                putBoolean(EXTRA_IS_READER_PLAYBACK, isReaderPlayback)
            }

            val prefix = if (isReaderPlayback) "reader:" else ""
            MediaItem.Builder()
                .setMediaId("$prefix${reciterId}:${surah.number}:$ayahNum")
                .setUri(uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("سورة ${surah.nameArabic} • الآية $ayahNum")
                        .setArtist(reciter.nameArabic)
                        .setAlbumTitle("سهام الإسلام")
                        .setExtras(extras)
                        .build()
                )
                .build()
        }
    }

    private fun applyRepeatModeToPlayer(player: Player, mode: RepeatModeOption) {
        player.repeatMode = when (mode) {
            RepeatModeOption.NONE -> Player.REPEAT_MODE_OFF
            RepeatModeOption.SINGLE_AYAH -> Player.REPEAT_MODE_ONE
            RepeatModeOption.AYAH_RANGE -> Player.REPEAT_MODE_ALL
        }
    }

    private suspend fun ensureController(): Player = connectMutex.withLock {
        controller?.let { existing ->
            if (existing !is MediaController || existing.isConnected) return existing
        }

        val testProvider = testPlayerProvider
        if (testProvider != null) {
            val testPlayer = testProvider.invoke()
            testPlayer.addListener(playerListener)
            controller = testPlayer
            return testPlayer
        }

        val sessionToken = SessionToken(
            context,
            ComponentName(context, QuranAudioService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        val connected = suspendCancellableCoroutine<MediaController> { cont ->
            future.addListener(
                {
                    try {
                        cont.resume(future.get())
                    } catch (e: Exception) {
                        cont.resumeWithException(e)
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
            cont.invokeOnCancellation { future.cancel(true) }
        }
        connected.addListener(playerListener)
        controller = connected
        connected
    }

    @androidx.annotation.VisibleForTesting
    internal fun resetControllerForTesting() {
        controller?.removeListener(playerListener)
        (controller as? MediaController)?.release()
        controller = null
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val playbackState = controller?.playbackState
            _state.update { cur ->
                if (!cur.hasReaderSession) {
                    cur.copy(isPlaying = isPlaying)
                } else if (isPlaying) {
                    cur.copy(
                        isPlaying = true,
                        isBuffering = false,
                        readerActiveSurahNumber = cur.currentSurahNumber,
                        readerActiveAyahNumber = cur.currentAyahNumber,
                        readerPausedSurahNumber = cur.currentSurahNumber,
                        readerPausedAyahNumber = cur.currentAyahNumber
                    )
                } else if (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_ENDED) {
                    cur.copy(isPlaying = false)
                } else {
                    cur.copy(
                        isPlaying = false,
                        isBuffering = false,
                        readerActiveSurahNumber = null,
                        readerActiveAyahNumber = null,
                        readerPausedSurahNumber = cur.currentSurahNumber,
                        readerPausedAyahNumber = cur.currentAyahNumber
                    )
                }
            }
            if (!isPlaying) {
                val cur = _state.value
                val pos = controller?.currentPosition ?: 0L
                scope.launch {
                    audioPreferencesRepository.saveListeningPosition(
                        cur.currentSurahNumber,
                        cur.currentAyahNumber,
                        pos
                    )
                    if (cur.hasReaderSession) {
                        readingPreferencesRepository?.saveReadingPosition(
                            cur.currentSurahNumber,
                            cur.currentAyahNumber,
                            0
                        )
                    }
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val nowPlaying = controller?.isPlaying == true
            _state.update { cur ->
                when {
                    cur.hasReaderSession && playbackState == Player.STATE_ENDED -> {
                        cur.copy(
                            isPlaying = false,
                            isBuffering = false,
                            hasReaderSession = false,
                            readerActiveSurahNumber = null,
                            readerActiveAyahNumber = null,
                            readerPausedSurahNumber = null,
                            readerPausedAyahNumber = null
                        )
                    }
                    cur.hasReaderSession -> {
                        val active = nowPlaying || playbackState == Player.STATE_BUFFERING
                        cur.copy(
                            isBuffering = playbackState == Player.STATE_BUFFERING,
                            isPlaying = nowPlaying,
                            readerActiveSurahNumber = if (active) cur.currentSurahNumber else null,
                            readerActiveAyahNumber = if (active) cur.currentAyahNumber else null
                        )
                    }
                    else -> {
                        cur.copy(
                            isBuffering = playbackState == Player.STATE_BUFFERING,
                            isPlaying = nowPlaying
                        )
                    }
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val extras = mediaItem?.mediaMetadata?.extras ?: return
            val surahNum = extras.getInt(EXTRA_SURAH, _state.value.currentSurahNumber)
            val surahName = extras.getString(EXTRA_SURAH_NAME) ?: _state.value.currentSurahName
            val ayahCount = extras.getInt(EXTRA_AYAH_COUNT, _state.value.currentAyahCount)
            val ayahNum = extras.getInt(EXTRA_AYAH, _state.value.currentAyahNumber)
            val isReaderItem = extras.getBoolean(EXTRA_IS_READER_PLAYBACK, false)
            val shouldHighlight = controller?.let {
                it.isPlaying || it.playWhenReady || it.playbackState == Player.STATE_BUFFERING
            } == true

            _state.update { cur ->
                if (isReaderItem) {
                    cur.copy(
                        hasActiveSession = true,
                        hasReaderSession = true,
                        currentSurahNumber = surahNum,
                        currentSurahName = surahName,
                        currentAyahCount = ayahCount,
                        currentAyahNumber = ayahNum,
                        readerPausedSurahNumber = surahNum,
                        readerPausedAyahNumber = ayahNum,
                        readerActiveSurahNumber = if (shouldHighlight) surahNum else null,
                        readerActiveAyahNumber = if (shouldHighlight) ayahNum else null
                    )
                } else {
                    cur.copy(
                        hasActiveSession = true,
                        currentSurahNumber = surahNum,
                        currentSurahName = surahName,
                        currentAyahCount = ayahCount,
                        currentAyahNumber = ayahNum
                    )
                }
            }
            scope.launch {
                audioPreferencesRepository.saveListeningPosition(surahNum, ayahNum, 0L)
                if (isReaderItem) {
                    readingPreferencesRepository?.saveReadingPosition(surahNum, ayahNum, 0)
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val offline = !downloadManager.isNetworkAvailable()
            val message = if (offline) {
                OFFLINE_RECITATION_MESSAGE
            } else {
                "تعذّر تشغيل التلاوة من المصدر. اضغط لإعادة المحاولة."
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    readerActiveSurahNumber = null,
                    readerActiveAyahNumber = null,
                    errorMessage = message
                )
            }
        }
    }

    companion object {
        const val OFFLINE_RECITATION_MESSAGE = "محتاج نت للتلاوة"
        private const val EXTRA_SURAH = "surah_num"
        private const val EXTRA_SURAH_NAME = "surah_name"
        private const val EXTRA_AYAH_COUNT = "ayah_count"
        private const val EXTRA_AYAH = "ayah_num"
        private const val EXTRA_IS_READER_PLAYBACK = "is_reader_playback"
    }
}
