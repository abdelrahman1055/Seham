package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name and bundled font resources are present`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("سهام الإسلام", appName)

        // Verify bundled fonts exist and open cleanly
        context.resources.openRawResource(R.font.amiri_quran).use { stream ->
            assertTrue(stream.readBytes().isNotEmpty())
        }
        context.resources.openRawResource(R.font.cairo).use { stream ->
            assertTrue(stream.readBytes().isNotEmpty())
        }
    }
}
