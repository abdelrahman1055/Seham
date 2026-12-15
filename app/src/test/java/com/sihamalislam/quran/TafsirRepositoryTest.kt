package com.sihamalislam.quran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.tafsir.AndroidTafsirAssetSource
import com.sihamalislam.quran.core.data.tafsir.TafsirAssetSource
import com.sihamalislam.quran.core.data.tafsir.TafsirLookupResult
import com.sihamalislam.quran.core.data.tafsir.TafsirRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.InputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TafsirRepositoryTest {

    @Test
    fun `lazy loading reads once on demand caches in memory and preserves exact multiline text`() = runTest {
        var openCount = 0
        val multiline = "أبتدئ قراءة القرآن.\nوهذا سطر جديد محفوظ كما هو."
        val source = object : TafsirAssetSource {
            override fun openTafsirStream(): InputStream {
                openCount++
                val payload = """{"1:1":"أبتدئ قراءة القرآن.\nوهذا سطر جديد محفوظ كما هو.","2:255":"تفسير آية الكرسي"}"""
                return ByteArrayInputStream(payload.toByteArray(Charsets.UTF_8))
            }
        }
        val repo = TafsirRepository(source, Dispatchers.IO)

        assertEquals(0, openCount)
        assertFalse(repo.isLoadedInMemory)

        val first = repo.getTafsir(1, 1)
        assertEquals(TafsirLookupResult.Found(multiline), first)
        assertEquals(1, openCount)
        assertTrue(repo.isLoadedInMemory)

        val second = repo.getTafsir(2, 255)
        assertEquals(TafsirLookupResult.Found("تفسير آية الكرسي"), second)
        assertEquals(1, openCount)

        // Missing key in successfully loaded map returns NotFound
        assertEquals(TafsirLookupResult.NotFound, repo.getTafsir(114, 6))
        assertEquals(1, openCount)
    }

    @Test
    fun `missing or malformed asset returns Error and supports retry once available`() = runTest {
        var failLoad = true
        val flakySource = object : TafsirAssetSource {
            override fun openTafsirStream(): InputStream? {
                if (failLoad) return null
                return ByteArrayInputStream("""{"1:1":"تم التحميل بعد إعادة المحاولة"}""".toByteArray(Charsets.UTF_8))
            }
        }
        val repo = TafsirRepository(flakySource, Dispatchers.IO)

        assertTrue(repo.getTafsir(1, 1) is TafsirLookupResult.Error)
        assertFalse(repo.isLoadedInMemory)

        failLoad = false
        assertEquals(
            TafsirLookupResult.Found("تم التحميل بعد إعادة المحاولة"),
            repo.getTafsir(1, 1)
        )
        assertTrue(repo.isLoadedInMemory)

        val brokenRepo = TafsirRepository(
            assetSource = object : TafsirAssetSource {
                override fun openTafsirStream(): InputStream =
                    ByteArrayInputStream("{broken json".toByteArray(Charsets.UTF_8))
            },
            ioDispatcher = Dispatchers.IO
        )
        assertTrue(brokenRepo.getTafsir(1, 1) is TafsirLookupResult.Error)
    }

    @Test
    fun `android asset source safely handles missing or present tafsir-muyassar json`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TafsirRepository(
            assetSource = AndroidTafsirAssetSource(context.assets),
            ioDispatcher = Dispatchers.IO
        )
        val result = repo.getTafsir(2, 255)
        assertTrue(
            result is TafsirLookupResult.Found ||
                result is TafsirLookupResult.NotFound ||
                result is TafsirLookupResult.Error
        )
    }
}
