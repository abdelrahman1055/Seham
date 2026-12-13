package com.sihamalislam.quran

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.integrity.AndroidQuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranIntegrityVerifier
import com.sihamalislam.quran.core.data.preferences.ReadingPreferencesRepository
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuranDatabaseAndRepositoryTest {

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
    fun `repository seeds 114 surahs and 6236 ayahs and supports bookmarks notes highlights`() = runTest {
        val repo = QuranRepository(
            quranDao = database.quranDao(),
            verifier = QuranIntegrityVerifier(AndroidQuranAssetSource(context.assets)),
            ioDispatcher = Dispatchers.Unconfined
        )

        val state = repo.initializeAndVerify()
        assertTrue(state is QuranIntegrityState.Verified)
        assertEquals(114, database.quranDao().getSurahCount())
        assertEquals(6236, database.quranDao().getAyahCount())

        val juzs = repo.observeJuzIndex().first()
        assertEquals(30, juzs.size)

        // Toggle bookmark on Surah 2 Ayah 255
        val added = repo.toggleBookmark(2, 255, "البقرة")
        assertTrue(added)
        assertEquals(1, repo.observeAllBookmarks().first().size)

        // Save note and highlight
        repo.saveNote(2, 255, "آية الكرسي")
        repo.setHighlight(2, 255, HighlightColor.GOLD)

        val notes = repo.observeNotesForSurah(2).first()
        assertEquals("آية الكرسي", notes[255]?.noteText)

        val highlights = repo.observeHighlightsForSurah(2).first()
        assertEquals(HighlightColor.GOLD, highlights[255]?.color)

        val removed = repo.toggleBookmark(2, 255, "البقرة")
        assertFalse(removed)
        assertTrue(repo.observeAllBookmarks().first().isEmpty())
    }

    @Test
    fun `failed asset verification purges database and halts with no fallback text`() = runTest {
        val realSource = AndroidQuranAssetSource(context.assets)
        val validRepo = QuranRepository(
            quranDao = database.quranDao(),
            verifier = QuranIntegrityVerifier(realSource),
            ioDispatcher = Dispatchers.Unconfined
        )
        assertTrue(validRepo.initializeAndVerify() is QuranIntegrityState.Verified)
        assertEquals(6236, database.quranDao().getAyahCount())

        // Now simulate tampered asset source
        val corruptedSource = object : QuranAssetSource {
            override fun readAssetBytes(fileName: String): ByteArray {
                val bytes = realSource.readAssetBytes(fileName)
                return if (fileName == QuranIntegrityVerifier.UTHMANI_FILE) {
                    bytes.copyOf(bytes.size - 10)
                } else {
                    bytes
                }
            }
        }
        val failingRepo = QuranRepository(
            quranDao = database.quranDao(),
            verifier = QuranIntegrityVerifier(corruptedSource),
            ioDispatcher = Dispatchers.Unconfined
        )
        val failedState = failingRepo.initializeAndVerify()
        assertTrue(failedState is QuranIntegrityState.Failed)
        assertEquals(0, database.quranDao().getSurahCount())
        assertEquals(0, database.quranDao().getAyahCount())
    }

    @Test
    fun `reading position persists in datastore`() = runTest {
        val prefsRepo = ReadingPreferencesRepository(context)
        prefsRepo.saveReadingPosition(surahNumber = 18, ayahNumber = 10, scrollOffset = 42)
        val saved = prefsRepo.preferences.first()
        assertEquals(18, saved.position.surahNumber)
        assertEquals(10, saved.position.ayahNumber)
        assertEquals(42, saved.position.scrollOffset)
    }
}
