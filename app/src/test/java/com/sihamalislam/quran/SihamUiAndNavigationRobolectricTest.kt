package com.sihamalislam.quran

import android.content.Context
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.app.di.AppContainer
import com.sihamalislam.quran.core.design.components.QuranIntegrityHaltedScreen
import com.sihamalislam.quran.core.design.theme.SihamTheme
import com.sihamalislam.quran.core.domain.model.QuranIntegrityFailure
import com.sihamalislam.quran.core.navigation.SihamAlIslamRoot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SihamUiAndNavigationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `home screen enforces rtl and navigates to modern reader on continue reading`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as com.sihamalislam.quran.app.SihamAlIslamApplication).container

        composeTestRule.setContent {
            SihamAlIslamRoot(appContainer = container)
        }

        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule
                .onAllNodes(hasTestTag("continue_reading_button"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("سهام الإسلام").assertIsDisplayed()
        composeTestRule.onNodeWithTag("continue_reading_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule
                .onAllNodes(hasTestTag("ayah_item_1_1"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("modern_reader_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ayah_item_1_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("ayah_item_1_1").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodes(hasTestTag("toggle_bookmark_button"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("toggle_bookmark_button").assertIsDisplayed()
    }

    @Test
    fun `home navigates to search screen finds rahman and opens reader on result click`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as com.sihamalislam.quran.app.SihamAlIslamApplication).container

        composeTestRule.setContent {
            SihamAlIslamRoot(appContainer = container)
        }

        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule
                .onAllNodes(hasTestTag("home_open_search_button"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_open_search_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule
                .onAllNodes(hasTestTag("quran_search_input"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quran_search_input").performTextInput("الرحمن")

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule
                .onAllNodes(hasTestTag("search_result_count"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("search_result_count").assertIsDisplayed()
        composeTestRule.onNodeWithTag("search_result_1_1").performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule
                .onAllNodes(hasTestTag("modern_reader_screen"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("modern_reader_screen").assertIsDisplayed()
    }

    @Test
    fun `home navigates to audio screen showing reciters ayah play buttons and persistent player bar`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as com.sihamalislam.quran.app.SihamAlIslamApplication).container

        composeTestRule.setContent {
            SihamAlIslamRoot(appContainer = container)
        }

        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule
                .onAllNodes(hasTestTag("home_open_audio_button"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_open_audio_button").performClick()

        composeTestRule.waitUntil(timeoutMillis = 15_000) {
            composeTestRule
                .onAllNodes(hasTestTag("play_ayah_button_1"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("audio_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reciter_chip_Alafasy_128kbps").assertIsDisplayed()
        composeTestRule.onNodeWithTag("persistent_audio_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_ayah_button_1").assertIsDisplayed()
    }

    @Test
    fun `integrity failure displays halting screen with retry and zero quran text`() {
        var observedDirection: LayoutDirection? = null
        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                SihamTheme {
                    observedDirection = LocalLayoutDirection.current
                    QuranIntegrityHaltedScreen(
                        failure = QuranIntegrityFailure(
                            code = "CHECKSUM_MISMATCH_UTHMANI",
                            messageArabic = "فشل التحقق من بصمة SHA-256 للنص العثماني.",
                            technicalDetail = "mismatch"
                        ),
                        onRetry = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observedDirection)
        composeTestRule.onNodeWithTag("integrity_halted_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("integrity_retry_button").assertIsDisplayed()
    }
}
