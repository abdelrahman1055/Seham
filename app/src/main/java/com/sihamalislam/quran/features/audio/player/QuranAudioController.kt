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
    val currentSurahNumber: Int = 1,
    val currentSurahName: String = "الفاتحة",
    val currentAyahNumber: Int = 1,
    val currentAyahCount: Int = 7,
    val reciterId: String = RecitersCatalog.reciters.first().id,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.NONE,
    val rangeStartAyah: Int = 1,
    val rangeEndAyah: Int = 7,
    val errorMessage: String? = null
)

class QuranAudioController(
    private val context: Context,
    private val quranRepository: QuranRepository,
    private val audioPreferencesRepository: AudioPreferencesRepository,
    private val downloadManager: QuranAudioDownloadManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()
    private var controller: MediaController? = null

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
                    rangeEndAyah = prefs.rangeEndAyah
                )
            }
        }
    }

    fun playAyah(surah: Surah, ayahNumber: Int) {
        scope.launch {
            val current = _state.value
            val clampedAyah = ayahNumber.coerceIn(1, surah.ayahCount)
            val hasLocal = downloadManager.getLocalAyahFileIfExists(
                reciterId = current.reciterId,
                surahNumber = surah.number,
                ayahNumber = clampedAyah
            ) != null

            if (!hasLocal && !downloadManager.isNetworkAvailable()) {
                _state.update {
                    it.copy(
                        currentSurahNumber = surah.number,
                        currentSurahName = surah.nameArabic,
                        currentAyahNumber = clampedAyah,
                        currentAyahCount = surah.ayahCount,
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "انقطع الاتصال بالإنترنت. تحقق من الشبكة أو نزّل السورة للاستماع أوفلاين."
                    )
                }
                return@launch
            }

            _state.update {
                it.copy(
                    hasActiveSession = true,
                    currentSurahNumber = surah.number,
                    currentSurahName = surah.nameArabic,
                    currentAyahNumber = clampedAyah,
                    currentAyahCount = surah.ayahCount,
                    isBuffering = true,
                    errorMessage = null
                )
            }

            runCatching {
                val player = ensureController()
                val items = buildQueueItems(
                    surah = surah,
                    reciterId = current.reciterId,
                    repeatMode = current.repeatMode,
                    rangeStart = current.rangeStartAyah,
                    rangeEnd = current.rangeEndAyah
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
            playAyah(surah, cur.currentAyahNumber)
        }
    }

    fun selectReciter(reciterId: String) {
        scope.launch {
            audioPreferencesRepository.saveReciter(reciterId)
            val wasPlaying = _state.value.isPlaying
            val cur = _state.value
            _state.update { it.copy(reciterId = reciterId, errorMessage = null) }
            if (wasPlaying || cur.hasActiveSession) {
                val surah = quranRepository.getSurah(cur.currentSurahNumber) ?: return@launch
                if (wasPlaying) {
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
            if (cur.hasActiveSession) {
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
        val prefs = audioPreferencesRepository.preferences.first()
        val reciterId = prefs.reciterId
        val localFile = downloadManager.getLocalAyahFileIfExists(
            reciterId = reciterId,
            surahNumber = surah.number,
            ayahNumber = clampedAyah
        )
        if (localFile == null && !downloadManager.isNetworkAvailable()) {
            return TalqeenAudioResult.OfflineOrUnavailable(
                "لا يوجد اتصال بالإنترنت ولم يتم تنزيل السورة أوفلاين."
            )
        }

        val uri = if (localFile != null) {
            Uri.fromFile(localFile)
        } else {
            Uri.parse(RecitersCatalog.buildAyahUrl(reciterId, surah.number, clampedAyah))
        }
        val reciter = RecitersCatalog.findById(reciterId)
        val extras = Bundle().apply {
            putInt(EXTRA_SURAH, surah.number)
            putString(EXTRA_SURAH_NAME, surah.nameArabic)
            putInt(EXTRA_AYAH_COUNT, surah.ayahCount)
            putInt(EXTRA_AYAH, clampedAyah)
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
                                    "تعذّر تشغيل التلاوة حاليًا."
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

    private fun buildQueueItems(
        surah: Surah,
        reciterId: String,
        repeatMode: RepeatModeOption,
        rangeStart: Int,
        rangeEnd: Int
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
            }

            MediaItem.Builder()
                .setMediaId("${reciterId}:${surah.number}:$ayahNum")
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

    private suspend fun ensureController(): MediaController = connectMutex.withLock {
        controller?.let { if (it.isConnected) return it }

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

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (!isPlaying) {
                val cur = _state.value
                val pos = controller?.currentPosition ?: 0L
                scope.launch {
                    audioPreferencesRepository.saveListeningPosition(
                        cur.currentSurahNumber,
                        cur.currentAyahNumber,
                        pos
                    )
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    isPlaying = controller?.isPlaying == true
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val extras = mediaItem?.mediaMetadata?.extras ?: return
            val surahNum = extras.getInt(EXTRA_SURAH, _state.value.currentSurahNumber)
            val surahName = extras.getString(EXTRA_SURAH_NAME) ?: _state.value.currentSurahName
            val ayahCount = extras.getInt(EXTRA_AYAH_COUNT, _state.value.currentAyahCount)
            val ayahNum = extras.getInt(EXTRA_AYAH, _state.value.currentAyahNumber)

            _state.update {
                it.copy(
                    hasActiveSession = true,
                    currentSurahNumber = surahNum,
                    currentSurahName = surahName,
                    currentAyahCount = ayahCount,
                    currentAyahNumber = ayahNum
                )
            }
            scope.launch {
                audioPreferencesRepository.saveListeningPosition(surahNum, ayahNum, 0L)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val offline = !downloadManager.isNetworkAvailable()
            val message = if (offline) {
                "انقطع الاتصال بالإنترنت أثناء التلاوة. أعد الاتصال أو نزّل السورة للاستماع أوفلاين."
            } else {
                "تعذّر تشغيل ملف التلاوة من المصدر. اضغط لإعادة المحاولة."
            }
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = message
                )
            }
        }
    }

    companion object {
        private const val EXTRA_SURAH = "surah_num"
        private const val EXTRA_SURAH_NAME = "surah_name"
        private const val EXTRA_AYAH_COUNT = "ayah_count"
        private const val EXTRA_AYAH = "ayah_num"
    }
}
