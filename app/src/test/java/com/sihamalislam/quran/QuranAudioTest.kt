package com.sihamalislam.quran

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.core.database.entity.AudioDownloadEntity
import com.sihamalislam.quran.core.domain.model.DownloadStatus
import com.sihamalislam.quran.core.domain.model.ReadingFontSizePreset
import com.sihamalislam.quran.core.domain.model.RepeatModeOption
import com.sihamalislam.quran.features.audio.data.AudioPreferencesRepository
import com.sihamalislam.quran.features.audio.data.AudioSourceManager
import com.sihamalislam.quran.features.audio.data.InvalidAudioContentException
import com.sihamalislam.quran.features.audio.data.QuranAudioDownloadManager
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.audio.player.QuranAudioCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuranAudioTest {

    private lateinit var context: Context
    private lateinit var database: SihamDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SihamDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `everyayah url builder formats 3-digit surah and ayah correctly for all reciters`() {
        assertEquals("Alafasy_128kbps", RecitersCatalog.reciters.first().id)
        assertEquals(200L * 1024L * 1024L, QuranAudioCache.MAX_CACHE_BYTES)
        assertEquals(
            "https://everyayah.com/data/Alafasy_128kbps/001001.mp3",
            RecitersCatalog.buildAyahUrl("Alafasy_128kbps", 1, 1)
        )
        assertEquals(
            "https://everyayah.com/data/Husary_128kbps/002255.mp3",
            RecitersCatalog.buildAyahUrl("Husary_128kbps", 2, 255)
        )
        assertEquals(
            "https://everyayah.com/data/Minshawy_Murattal_128kbps/114006.mp3",
            RecitersCatalog.buildAyahUrl("Minshawy_Murattal_128kbps", 114, 6)
        )
        assertEquals(
            "https://everyayah.com/data/Abdul_Basit_Murattal_192kbps/018010.mp3",
            RecitersCatalog.buildAyahUrl("Abdul_Basit_Murattal_192kbps", 18, 10)
        )
    }

    @Test
    fun `audio preferences persist reciter speed repeat range and listening position`() = runTest {
        val repo = AudioPreferencesRepository(context)
        assertFalse(repo.preferences.first().hasSavedListeningPosition)

        repo.saveReciter("Husary_128kbps")
        repo.saveListeningPosition(surahNumber = 36, ayahNumber = 12, positionMs = 4500L)
        repo.savePlaybackSpeed(1.25f)
        repo.saveRepeatConfig(RepeatModeOption.AYAH_RANGE, startAyah = 3, endAyah = 9)

        val prefs = repo.preferences.first()
        assertTrue(prefs.hasSavedListeningPosition)
        assertEquals("Husary_128kbps", prefs.reciterId)
        assertEquals(36, prefs.lastSurahNumber)
        assertEquals(12, prefs.lastAyahNumber)
        assertEquals(4500L, prefs.lastPositionMs)
        assertEquals(1.25f, prefs.playbackSpeed)
        assertEquals(RepeatModeOption.AYAH_RANGE, prefs.repeatMode)
        assertEquals(3, prefs.rangeStartAyah)
        assertEquals(9, prefs.rangeEndAyah)
    }

    @Test
    fun `reading preferences track saved position recent 5 distinct surahs and font presets`() = runTest {
        val repo = ReadingPreferencesRepository(context)
        repo.clearReadingPositions()

        val initial = repo.preferences.first()
        assertFalse(initial.hasSavedPosition)
        assertTrue(initial.recentPositions.isEmpty())

        listOf(1 to 5, 2 to 255, 18 to 10, 36 to 1, 55 to 13, 67 to 2, 2 to 286).forEachIndexed { idx, (s, a) ->
            repo.saveReadingPosition(surahNumber = s, ayahNumber = a, timestampMillis = 1000L + idx)
        }

        val updated = repo.preferences.first()
        assertTrue(updated.hasSavedPosition)
        assertEquals(2, updated.position.surahNumber)
        assertEquals(286, updated.position.ayahNumber)
        assertEquals(5, updated.recentPositions.size)
        assertEquals(listOf(2, 67, 55, 36, 18), updated.recentPositions.map { it.surahNumber })

        repo.setFontSizePreset(ReadingFontSizePreset.LARGE)
        assertEquals(ReadingFontSizePreset.LARGE, repo.preferences.first().fontSizePreset)
        repo.setFontSizePreset(ReadingFontSizePreset.MEDIUM)

        repo.clearReadingPositions()
        assertFalse(repo.preferences.first().hasSavedPosition)
    }

    @Test
    fun `download manager resolves local files and deletes surah downloads cleanly`() = runTest {
        val dao = database.quranDao()
        val manager = QuranAudioDownloadManager(
            context = context,
            quranDao = dao,
            ioDispatcher = Dispatchers.Unconfined
        )

        val surahDir = File(File(File(context.filesDir, "audio"), "Alafasy_128kbps"), "001")
        surahDir.mkdirs()
        val ayahFile = File(surahDir, "001001.mp3")
        ayahFile.writeBytes(byteArrayOf(1, 2, 3, 4))

        dao.upsertAudioDownload(
            AudioDownloadEntity(
                reciterId = "Alafasy_128kbps",
                surahNumber = 1,
                surahNameArabic = "الفاتحة",
                totalAyahs = 7,
                downloadedAyahs = 7,
                totalBytes = 4L,
                status = DownloadStatus.DOWNLOADED.name,
                updatedAtMillis = 100L
            )
        )

        val resolved = manager.getLocalAyahFileIfExists("Alafasy_128kbps", 1, 1)
        assertTrue(resolved != null && resolved.exists())

        manager.deleteSurahDownload("Alafasy_128kbps", 1)
        assertNull(manager.getLocalAyahFileIfExists("Alafasy_128kbps", 1, 1))
        assertNull(dao.getAudioDownload("Alafasy_128kbps", 1))
    }

    @Test
    fun `audio source manager validates candidate urls content type and audio headers`() {
        val candidates = AudioSourceManager.getCandidateAyahUrls("Alafasy_128kbps", 2, 255)
        assertTrue(candidates.size >= 2)
        assertEquals("https://everyayah.com/data/Alafasy_128kbps/002255.mp3", candidates[0])
        assertEquals("https://www.everyayah.com/data/Alafasy_128kbps/002255.mp3", candidates[1])

        assertTrue(AudioSourceManager.isAudioContentType("audio/mpeg"))
        assertTrue(AudioSourceManager.isAudioContentType("audio/mp3"))
        assertFalse(AudioSourceManager.isAudioContentType("text/html; charset=utf-8"))
        assertFalse(AudioSourceManager.isAudioContentType("application/json"))

        // Valid ID3 header: 'I', 'D', '3'
        val id3Header = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x03)
        assertTrue(AudioSourceManager.isAudioMagicHeader(id3Header))

        // Valid MPEG sync: 0xFF 0xFB
        val mpegHeader = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64)
        assertTrue(AudioSourceManager.isAudioMagicHeader(mpegHeader))

        // Invalid / HTML header: 'H', 'T', 'M', 'L'
        val htmlHeader = byteArrayOf('<'.code.toByte(), '!'.code.toByte(), 'D'.code.toByte(), 'O'.code.toByte())
        assertFalse(AudioSourceManager.isAudioMagicHeader(htmlHeader))
    }

    @Test
    fun `audio source manager validates file size and rejects corrupted audio`() {
        val testFile = File(context.cacheDir, "test_audio.mp3")

        // Too small (< 3072 bytes)
        testFile.writeBytes(byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0))
        val tooSmall = runCatching { AudioSourceManager.validateDownloadedAyahFile(testFile) }
        assertTrue(tooSmall.isFailure)
        assertTrue(tooSmall.exceptionOrNull() is InvalidAudioContentException)
        assertFalse(testFile.exists())

        // Large enough but HTML content
        val htmlBytes = ByteArray(4096) { 'A'.code.toByte() }
        htmlBytes[0] = '<'.code.toByte()
        htmlBytes[1] = 'h'.code.toByte()
        htmlBytes[2] = 't'.code.toByte()
        htmlBytes[3] = 'm'.code.toByte()
        testFile.writeBytes(htmlBytes)
        val htmlResult = runCatching { AudioSourceManager.validateDownloadedAyahFile(testFile) }
        assertTrue(htmlResult.isFailure)
        assertFalse(testFile.exists())

        // Valid ID3 audio file > 3KB
        val validBytes = ByteArray(4096)
        validBytes[0] = 'I'.code.toByte()
        validBytes[1] = 'D'.code.toByte()
        validBytes[2] = '3'.code.toByte()
        validBytes[3] = 0x03
        testFile.writeBytes(validBytes)
        val validResult = runCatching { AudioSourceManager.validateDownloadedAyahFile(testFile) }
        assertTrue(validResult.isSuccess)
        assertTrue(testFile.exists())
        testFile.delete()
    }

    @Test
    fun `cancel download removes downloading status and cleans up temporary files`() = runTest {
        val dao = database.quranDao()
        val manager = QuranAudioDownloadManager(
            context = context,
            quranDao = dao,
            ioDispatcher = Dispatchers.Unconfined
        )

        dao.upsertAudioDownload(
            AudioDownloadEntity(
                reciterId = "Alafasy_128kbps",
                surahNumber = 2,
                surahNameArabic = "البقرة",
                totalAyahs = 286,
                downloadedAyahs = 10,
                totalBytes = 500000L,
                status = DownloadStatus.DOWNLOADING.name,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        val surahDir = File(File(File(context.filesDir, "audio"), "Alafasy_128kbps"), "002")
        surahDir.mkdirs()
        val tmpFile = File(surahDir, "002011.mp3.tmp")
        tmpFile.writeBytes(byteArrayOf(1, 2, 3))
        assertTrue(tmpFile.exists())

        manager.cancelDownload("Alafasy_128kbps", 2)
        assertNull(dao.getAudioDownload("Alafasy_128kbps", 2))
        assertFalse(tmpFile.exists())
    }
}
