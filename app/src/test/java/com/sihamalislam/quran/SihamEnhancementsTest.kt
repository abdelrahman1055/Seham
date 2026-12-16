package com.sihamalislam.quran

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.core.design.i18n.stringsFor
import com.sihamalislam.quran.core.domain.model.AppLanguage
import com.sihamalislam.quran.features.adhkar.data.AdhkarRepository
import com.sihamalislam.quran.features.adhkar.domain.model.AdhkarCategoryType
import com.sihamalislam.quran.features.audio.data.RecitersCatalog
import com.sihamalislam.quran.features.prayer.data.EgyptianCitiesCatalog
import com.sihamalislam.quran.features.prayer.data.PrayerPreferencesRepository
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerPreferences
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.prayer.notification.PrayerNotificationScheduler
import com.sihamalislam.quran.features.prayer.ui.components.formatRemainingDuration
import com.sihamalislam.quran.features.prayer.ui.components.formatTime12h
import com.sihamalislam.quran.features.tasbeeh.domain.model.VibrationFeedbackMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SihamEnhancementsTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `adhkar repository persists counts across instances resets cleanly and auto resets on new day`() = runTest {
        var fakeDay = 20_000L
        val repo1 = AdhkarRepository(context = context, todayEpochDayProvider = { fakeDay })
        repo1.resetAllCounters()
        repo1.syncDailyResetIfNeeded()

        val raw = repo1.getRawList()
        assertTrue(raw.size >= 55)
        AdhkarCategoryType.entries.forEach { cat ->
            assertTrue(raw.any { it.category == cat.key })
        }

        // Increment m_2 (count target 3) twice and mark favorite
        val reachedOnFirst = repo1.incrementCount("m_2")
        val reachedOnSecond = repo1.incrementCount("m_2")
        assertFalse(reachedOnFirst)
        assertFalse(reachedOnSecond)
        repo1.toggleFavorite("m_2")

        // New instance on same day reads persisted count & favorite
        val repo2 = AdhkarRepository(context = context, todayEpochDayProvider = { fakeDay })
        val itemDay1 = repo2.observeAll().first().first { it.id == "m_2" }
        assertEquals(2, itemDay1.currentCount)
        assertTrue(itemDay1.isFavorite)

        // Search results reflect live count & favorite
        val searchHits = repo2.searchAdhkar("المعوذات").ifEmpty { repo2.searchAdhkar("الصمد") }
        val hitM2 = searchHits.first { it.id == "m_2" }
        assertEquals(2, hitM2.currentCount)
        assertTrue(hitM2.isFavorite)

        // Advance day -> daily auto-reset clears count but keeps favorite
        fakeDay = 20_001L
        val repoNextDay = AdhkarRepository(context = context, todayEpochDayProvider = { fakeDay })
        val itemDay2 = repoNextDay.observeAll().first().first { it.id == "m_2" }
        assertEquals(0, itemDay2.currentCount)
        assertTrue(itemDay2.isFavorite)

        // Cleanup favorite
        repoNextDay.toggleFavorite("m_2")
    }

    @Test
    fun `cities catalog keeps cairo default appends arab and international cities with valid zones`() {
        assertEquals("cairo", EgyptianCitiesCatalog.defaultCity.id)
        assertEquals("cairo", EgyptianCitiesCatalog.cities.first().id)
        assertTrue(EgyptianCitiesCatalog.cities.size > 50)

        val expectedCities = listOf("makkah", "riyadh", "dubai", "jerusalem", "london", "new_york", "tokyo", "kuala_lumpur")
        expectedCities.forEach { cityId ->
            val city = EgyptianCitiesCatalog.findCityById(cityId)
            assertEquals(cityId, city.id)
            val zone = ZoneId.of(city.timeZoneId)
            val times = PrayerTimeCalculator.calculate(
                date = LocalDate.of(2026, 6, 15),
                latitude = city.latitude,
                longitude = city.longitude,
                timeZoneId = zone.id,
                calculationMethod = CalculationMethod.MUSLIM_WORLD_LEAGUE,
                asrMethod = AsrJuristicMethod.STANDARD,
                hijriDayOffset = 0
            )
            assertTrue(times.fajr < times.sunrise)
            assertTrue(times.sunrise < times.dhuhr)
            assertTrue(times.dhuhr < times.asr)
            assertTrue(times.asr < times.maghrib)
            assertTrue(times.maghrib < times.isha)
        }
    }

    @Test
    fun `prayer notification scheduler computes upcoming alarms for enabled daily prayers`() = runTest {
        val repo = PrayerPreferencesRepository(context)
        repo.setNotificationsEnabled(true)
        repo.setPrayerNotificationEnabled(PrayerType.ASR, false)

        val prefs = repo.preferences.first()
        assertTrue(prefs.notificationsEnabled)
        assertTrue(prefs.isNotificationEnabledFor(PrayerType.FAJR))
        assertFalse(prefs.isNotificationEnabledFor(PrayerType.ASR))
        assertFalse(prefs.isNotificationEnabledFor(PrayerType.SUNRISE))

        val now = ZonedDateTime.of(2026, 6, 15, 10, 0, 0, 0, ZoneId.of("Africa/Cairo"))
        val alarms = PrayerNotificationScheduler.computeUpcomingAlarms(prefs, now)
        assertEquals(4, alarms.size)
        assertFalse(alarms.any { it.prayer == PrayerType.ASR })
        assertFalse(alarms.any { it.prayer == PrayerType.SUNRISE })
        assertTrue(alarms.all { it.triggerAtMillis > now.toInstant().toEpochMilli() })

        // Disabled master switch -> empty alarms
        val disabled = PrayerPreferences(notificationsEnabled = false)
        assertTrue(PrayerNotificationScheduler.computeUpcomingAlarms(disabled, now).isEmpty())
    }

    @Test
    fun `expanded reciters catalog keeps alafasy first and formats valid everyayah urls`() {
        assertEquals("Alafasy_128kbps", RecitersCatalog.reciters.first().id)
        assertTrue(RecitersCatalog.reciters.size >= 12)
        assertEquals(
            "https://everyayah.com/data/Yasser_Ad-Dussary_128kbps/001001.mp3",
            RecitersCatalog.buildAyahUrl("Yasser_Ad-Dussary_128kbps", 1, 1)
        )
        RecitersCatalog.reciters.forEach { reciter ->
            val url = RecitersCatalog.buildAyahUrl(reciter.id, 1, 1)
            assertTrue(url.startsWith("https://everyayah.com/data/"))
            assertTrue(url.endsWith("/001001.mp3"))
        }
    }

    @Test
    fun `stringsFor switches language cleanly and normalizer defaults daggerAsAlif true`() {
        val ar = stringsFor(AppLanguage.ARABIC_EG)
        val en = stringsFor(AppLanguage.ENGLISH)
        assertFalse(ar.isEnglish)
        assertTrue(en.isEnglish)
        assertEquals("Abdelrahman Samy", ar.developerNameValue)
        assertEquals("Abdelrahman Samy", en.developerNameValue)
        assertEquals("Morning Adhkar", en.adhkarCategoryTitle(AdhkarCategoryType.MORNING))
        assertEquals("Hanafi", en.asrMethodLabel(AsrJuristicMethod.HANAFI))
        assertEquals("Every Tap", en.vibrationModeLabel(VibrationFeedbackMode.ON_EACH_TAP))
        assertEquals("5:30 AM", formatTime12h(LocalTime.of(5, 30), isEnglish = true))
        assertEquals("2h 15m", formatRemainingDuration((2 * 3600 + 15 * 60) * 1000L, isEnglish = true))

        assertEquals(
            ArabicTextNormalizer.normalize("بِسْمِ", daggerAsAlif = true),
            ArabicTextNormalizer.normalize("بِسْمِ")
        )
    }
}
