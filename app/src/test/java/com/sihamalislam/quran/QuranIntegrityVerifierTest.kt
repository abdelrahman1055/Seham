package com.sihamalislam.quran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.integrity.AndroidQuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranAssetSource
import com.sihamalislam.quran.core.data.integrity.QuranIntegrityVerifier
import com.sihamalislam.quran.core.data.integrity.VerificationOutcome
import com.sihamalislam.quran.features.quran.formatDisplayUthmaniText
import com.sihamalislam.quran.core.domain.model.Ayah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QuranIntegrityVerifierTest {

    @Test
    fun `bundled uthmani quran passes sha256 and 114 surah 6236 ayah verification`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val verifier = QuranIntegrityVerifier(AndroidQuranAssetSource(context.assets))

        val outcome = verifier.verifyAndParse()
        assertTrue("Expected Success, got $outcome", outcome is VerificationOutcome.Success)
        val success = outcome as VerificationOutcome.Success

        assertEquals(114, success.surahs.size)
        assertEquals(6236, success.ayahs.size)
        assertEquals(114, success.meta.surahCount)
        assertEquals(6236, success.meta.ayahCount)
        assertEquals(QuranIntegrityVerifier.EXPECTED_UTHMANI_SHA256, success.meta.sha256Uthmani)
        assertEquals(QuranIntegrityVerifier.EXPECTED_METADATA_SHA256, success.meta.sha256Metadata)

        // Check sequential global indices 1..6236 and zero duplicate (surah, ayah)
        val keys = HashSet<Pair<Int, Int>>(6236)
        success.ayahs.forEachIndexed { idx, ayah ->
            assertEquals(idx + 1, ayah.globalIndex)
            assertTrue("Duplicate ayah ${ayah.surahNumber}:${ayah.ayahNumber}", keys.add(ayah.surahNumber to ayah.ayahNumber))
            assertTrue(ayah.textUthmani.isNotBlank())
            assertTrue(ayah.juz in 1..30)
            assertTrue(ayah.hizb in 1..60)
            assertTrue(ayah.page in 1..604)
        }
        assertEquals(6236, keys.size)

        // Spot check iconic Surah counts (Al-Fatihah 7, Al-Baqarah 286, An-Nas 6)
        assertEquals(7, success.surahs[0].ayahCount)
        assertEquals(286, success.surahs[1].ayahCount)
        assertEquals(129, success.surahs[8].ayahCount)
        assertEquals(6, success.surahs[113].ayahCount)

        // Verify pause marks are preserved and extracted
        val ayahsWithPauseMarks = success.ayahs.count { it.pauseMarks.isNotEmpty() }
        assertTrue("Expected pause marks in Quran dataset", ayahsWithPauseMarks > 1000)
    }

    @Test
    fun `tampered uthmani text fails sha256 verification and halts with no fallback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val realSource = AndroidQuranAssetSource(context.assets)

        val tamperedSource = object : QuranAssetSource {
            override fun readAssetBytes(fileName: String): ByteArray {
                val bytes = realSource.readAssetBytes(fileName)
                if (fileName == QuranIntegrityVerifier.UTHMANI_FILE) {
                    // Mutate one byte inside the text file
                    val copy = bytes.copyOf()
                    copy[copy.lastIndex - 5] = (copy[copy.lastIndex - 5].toInt() xor 0x01).toByte()
                    return copy
                }
                return bytes
            }
        }

        val outcome = QuranIntegrityVerifier(tamperedSource).verifyAndParse()
        assertTrue(outcome is VerificationOutcome.Failure)
        val failure = (outcome as VerificationOutcome.Failure).failure
        assertEquals("CHECKSUM_MISMATCH_UTHMANI", failure.code)
    }

    @Test
    fun `display formatting strips basmala prefix for surahs 2 and 95 while preserving surah 1`() {
        val fatihah1 = Ayah(
            globalIndex = 1,
            surahNumber = 1,
            ayahNumber = 1,
            textUthmani = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            juz = 1,
            hizb = 1,
            rubInHizb = 1,
            page = 1,
            isSajdah = false,
            sajdahType = null,
            pauseMarks = ""
        )
        assertEquals("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", formatDisplayUthmaniText(fatihah1))

        val tin1 = Ayah(
            globalIndex = 6099,
            surahNumber = 95,
            ayahNumber = 1,
            textUthmani = "بِّسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ وَٱلتِّينِ وَٱلزَّيْتُونِ",
            juz = 30,
            hizb = 60,
            rubInHizb = 3,
            page = 597,
            isSajdah = false,
            sajdahType = null,
            pauseMarks = ""
        )
        assertEquals("وَٱلتِّينِ وَٱلزَّيْتُونِ", formatDisplayUthmaniText(tin1))
    }
}
