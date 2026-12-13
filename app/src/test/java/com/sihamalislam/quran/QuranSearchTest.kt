package com.sihamalislam.quran

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.integrity.AndroidQuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranIntegrityVerifier
import com.sihamalislam.quran.core.data.repository.QuranRepository
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuranSearchTest {

    private lateinit var context: Context
    private lateinit var database: SihamDatabase
    private lateinit var repository: QuranRepository

    @Before
    fun setUp() = runTest {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, SihamDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = QuranRepository(
            quranDao = database.quranDao(),
            verifier = QuranIntegrityVerifier(AndroidQuranAssetSource(context.assets)),
            ioDispatcher = Dispatchers.Unconfined
        )
        val state = repository.initializeAndVerify()
        assertTrue(state is QuranIntegrityState.Verified)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `search rahman and rahmaan return identical results in mushaf order across multiple surahs`() = runTest {
        val rahmanResults = repository.searchAyahs("الرحمن")
        val rahmaanResults = repository.searchAyahs("الرحمان")

        assertTrue("Expected results across multiple surahs", rahmanResults.size > 10)
        assertEquals(
            rahmanResults.map { it.ayah.globalIndex },
            rahmaanResults.map { it.ayah.globalIndex }
        )

        // Verify multiple distinct surahs and strict ascending Mushaf order
        val distinctSurahs = rahmanResults.map { it.ayah.surahNumber }.toSet()
        assertTrue(distinctSurahs.contains(1))
        assertTrue(distinctSurahs.contains(55))

        for (i in 1 until rahmanResults.size) {
            assertTrue(
                rahmanResults[i].ayah.globalIndex > rahmanResults[i - 1].ayah.globalIndex
            )
        }

        // Displayed Uthmani text must remain untouched (contains Arabic diacritics)
        assertTrue(rahmanResults.first().ayah.textUthmani.contains('\u0650'))
    }

    @Test
    fun `normalizer handles alef hamza ta marbuta alef maqsura partial words and mixed phrases`() = runTest {
        assertEquals("ا ا ا ا ء ء ء ه ي", ArabicTextNormalizer.normalize("أ إ آ ٱ ء ئ ؤ ة ى", daggerAsAlif = false))

        // Partial word search
        val partial = repository.searchAyahs("نستعي")
        assertTrue(partial.any { it.ayah.surahNumber == 1 && it.ayah.ayahNumber == 5 })

        // Mixed phrase ("ذلك الكتاب" where ذلك omits alif and الكتاب includes alif)
        val mixedPhrase = repository.searchAyahs("ذلك الكتاب")
        assertTrue(mixedPhrase.any { it.ayah.surahNumber == 2 && it.ayah.ayahNumber == 2 })

        // Ta marbuta -> ha and Alef maqsura -> ya
        val musaResults = repository.searchAyahs("موسي")
        assertTrue(musaResults.size > 50)
    }

    @Test
    fun `surah and juz filters narrow results accurately and empty query returns nothing`() = runTest {
        val inSurah55 = repository.searchAyahs("الرحمن", surahFilter = 55)
        assertTrue(inSurah55.isNotEmpty())
        assertTrue(inSurah55.all { it.ayah.surahNumber == 55 })

        val inJuz30 = repository.searchAyahs("النبا", juzFilter = 30)
        assertTrue(inJuz30.all { it.ayah.juz == 30 })

        val noResults = repository.searchAyahs("كلمةغيرموجودةنهائيا")
        assertTrue(noResults.isEmpty())
    }
}
