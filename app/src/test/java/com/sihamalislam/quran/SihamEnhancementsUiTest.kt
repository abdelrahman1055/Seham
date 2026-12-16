package com.sihamalislam.quran

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.app.SihamAlIslamApplication
import com.sihamalislam.quran.core.design.i18n.LocalAppStrings
import com.sihamalislam.quran.core.design.theme.SihamTheme
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.core.navigation.SihamAlIslamRoot
import com.sihamalislam.quran.features.adhkar.ui.AdhkarScreen
import com.sihamalislam.quran.features.adhkar.ui.AdhkarViewModel
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.ui.PrayerTimesScreen
import com.sihamalislam.quran.features.prayer.ui.PrayerTimesViewModel
import com.sihamalislam.quran.features.qibla.ui.QiblaScreen
import com.sihamalislam.quran.features.qibla.ui.QiblaViewModel
import com.sihamalislam.quran.features.tasbeeh.ui.TasbeehScreen
import com.sihamalislam.quran.features.tasbeeh.ui.TasbeehViewModel
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SihamEnhancementsUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val container = (app as SihamAlIslamApplication).container
        kotlinx.coroutines.runBlocking {
            container.preferencesRepository.setAppLanguage(AppLanguage.ARABIC_EG)
            container.prayerPreferencesRepository.selectCity("cairo")
            container.prayerPreferencesRepository.setNotificationsEnabled(false)
        }
    }

    @Test
    fun `settings language switch toggles strings and layout direction dynamically`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as SihamAlIslamApplication).container

        composeTestRule.setContent {
            SihamAlIslamRoot(appContainer = container)
        }

        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule
                .onAllNodes(hasTestTag("nav_tab_settings"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("nav_tab_settings").performClick()

        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodes(hasTestTag("settings_language_english"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.onNodeWithTag("settings_language_english").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule
                .onAllNodes(hasTestTag("settings_screen"))
                .fetchSemanticsNodes()
                .isNotEmpty() &&
                kotlinx.coroutines.runBlocking {
                    container.preferencesRepository.preferences.first().appLanguage == AppLanguage.ENGLISH
                }
        }
        composeTestRule.waitForIdle()
        assertTrue(
            composeTestRule
                .onAllNodes(androidx.compose.ui.test.hasText("Settings"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        )
        composeTestRule.onNodeWithText("Home").assertIsDisplayed()

        // Toggle prayer notification master switch and disable Dhuhr in Settings
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("settings_prayer_notifications_card"))
        composeTestRule.onNodeWithTag("settings_prayer_notifications_switch").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            kotlinx.coroutines.runBlocking {
                container.prayerPreferencesRepository.preferences.first().notificationsEnabled
            }
        }
        composeTestRule.onNodeWithTag("settings_prayer_notify_dhuhr").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            kotlinx.coroutines.runBlocking {
                !container.prayerPreferencesRepository.preferences.first().notifyDhuhr
            }
        }

        // Restore defaults cleanly
        kotlinx.coroutines.runBlocking {
            container.preferencesRepository.setAppLanguage(AppLanguage.ARABIC_EG)
            container.prayerPreferencesRepository.setNotificationsEnabled(false)
            container.prayerPreferencesRepository.setPrayerNotificationEnabled(PrayerType.DHUHR, true)
        }
    }

    @Test
    fun `prayer screen city search filters expanded cities and selects makkah`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as SihamAlIslamApplication).container
        val vm = PrayerTimesViewModel(
            preferencesRepository = container.prayerPreferencesRepository,
            appContext = context
        )

        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalAppStrings provides com.sihamalislam.quran.core.design.i18n.ArabicEgStrings
            ) {
                SihamTheme {
                    PrayerTimesScreen(
                        viewModel = vm,
                        onNavigateBack = {},
                        onOpenQibla = {}
                    )
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule
                .onAllNodes(hasTestTag("change_city_button"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.onNodeWithTag("change_city_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodes(hasTestTag("city_search_field"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.onNodeWithTag("city_search_field").performTextInput("مكة")
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule
                .onAllNodes(hasTestTag("city_item_makkah"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("city_item_makkah").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            vm.uiState.value.currentCity.id == "makkah"
        }
        assertEquals("makkah", vm.uiState.value.currentCity.id)
    }

    @Test
    fun `prayer, qibla, adhkar, and tasbeeh screens render English headings when EnglishStrings active`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context as SihamAlIslamApplication).container

        val prayerVm = PrayerTimesViewModel(container.prayerPreferencesRepository, context)
        val qiblaVm = QiblaViewModel(
            preferencesRepository = container.prayerPreferencesRepository,
            sensorManager = container.qiblaSensorManager,
            appContext = context
        )
        val adhkarVm = AdhkarViewModel(container.adhkarRepository)
        val tasbeehVm = TasbeehViewModel(container.tasbeehPreferencesRepository)

        var currentScreen by androidx.compose.runtime.mutableStateOf("prayer")

        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalAppStrings provides com.sihamalislam.quran.core.design.i18n.EnglishStrings
            ) {
                SihamTheme {
                    when (currentScreen) {
                        "prayer" -> PrayerTimesScreen(prayerVm, onNavigateBack = {}, onOpenQibla = {})
                        "qibla" -> QiblaScreen(qiblaVm, onNavigateBack = {})
                        "adhkar" -> AdhkarScreen(adhkarVm, onNavigateBack = {})
                        else -> TasbeehScreen(tasbeehVm, onNavigateBack = {})
                    }
                }
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Prayer Times & Calendar"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Change City").assertIsDisplayed()

        composeTestRule.runOnUiThread { currentScreen = "qibla" }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Qibla Direction"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Distance to Kaaba").assertIsDisplayed()

        composeTestRule.runOnUiThread { currentScreen = "adhkar" }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Hisn Al-Muslim & Adhkar"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Morning Adhkar").assertIsDisplayed()

        composeTestRule.runOnUiThread { currentScreen = "tasbeeh" }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(androidx.compose.ui.test.hasText("Digital Tasbeeh"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Tap to count").assertIsDisplayed()
        composeTestRule.onNodeWithText("Completed Cycles")
            .performScrollTo()
            .assertIsDisplayed()
    }
}
