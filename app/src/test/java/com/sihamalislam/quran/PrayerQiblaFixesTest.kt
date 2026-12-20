package com.sihamalislam.quran

import com.sihamalislam.quran.features.prayer.adhan.AdhanSound
import com.sihamalislam.quran.features.prayer.domain.calculator.PrayerTimeCalculator
import com.sihamalislam.quran.features.prayer.domain.model.AsrJuristicMethod
import com.sihamalislam.quran.features.prayer.domain.model.CalculationMethod
import com.sihamalislam.quran.features.prayer.domain.model.PrayerOffsets
import com.sihamalislam.quran.features.prayer.domain.model.PrayerType
import com.sihamalislam.quran.features.qibla.domain.QiblaCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * اختبارات إصلاحات الصلاة والقبلة: التعديل اليدوي بالدقائق، تصحيح الانحراف
 * المغناطيسي، واختيار صوت الأذان.
 */
class PrayerQiblaFixesTest {

    private val date: LocalDate = LocalDate.of(2026, 12, 21)

    private fun times(offsets: PrayerOffsets) = PrayerTimeCalculator.calculate(
        date = date,
        latitude = 30.0444,
        longitude = 31.2357,
        timeZoneId = "Africa/Cairo",
        calculationMethod = CalculationMethod.EGYPTIAN,
        asrMethod = AsrJuristicMethod.STANDARD,
        hijriDayOffset = 0,
        offsets = offsets
    )

    @Test
    fun `manual offsets shift each prayer and leave sunrise untouched`() {
        val base = times(PrayerOffsets())
        val shifted = times(PrayerOffsets(fajr = 5, dhuhr = -3, asr = 2, maghrib = 4, isha = -1))

        assertEquals(base.fajr.plusMinutes(5), shifted.fajr)
        assertEquals(base.dhuhr.minusMinutes(3), shifted.dhuhr)
        assertEquals(base.asr.plusMinutes(2), shifted.asr)
        assertEquals(base.maghrib.plusMinutes(4), shifted.maghrib)
        assertEquals(base.isha.minusMinutes(1), shifted.isha)
        assertEquals(base.sunrise, shifted.sunrise)
    }

    @Test
    fun `offsets are clamped to the allowed range`() {
        assertEquals(PrayerOffsets.MAX_MINUTES, PrayerOffsets.clamp(999))
        assertEquals(PrayerOffsets.MIN_MINUTES, PrayerOffsets.clamp(-999))
        assertEquals(7, PrayerOffsets().withOffset(PrayerType.ISHA, 7).isha)
        assertEquals(
            PrayerOffsets.MAX_MINUTES,
            PrayerOffsets().withOffset(PrayerType.FAJR, 500).fajr
        )
        assertEquals(
            PrayerOffsets.MIN_MINUTES,
            PrayerOffsets().withOffset(PrayerType.ASR, -500).asr
        )
        assertTrue(PrayerOffsets().isDefault)
        assertFalse(PrayerOffsets(maghrib = 1).isDefault)
    }

    @Test
    fun `declination converts magnetic heading to true heading with wraparound`() {
        assertEquals(10.0, QiblaCalculator.applyDeclination(5.0, 5.0), 0.0001)
        assertEquals(359.0, QiblaCalculator.applyDeclination(357.0, 2.0), 0.0001)
        assertEquals(355.0, QiblaCalculator.applyDeclination(357.0, -2.0), 0.0001)
        assertEquals(4.0, QiblaCalculator.applyDeclination(0.0, 4.0), 0.0001)
    }

    @Test
    fun `qibla deviation is corrected by the magnetic declination`() {
        val bearing = QiblaCalculator.calculateQiblaBearing(30.0444, 31.2357)

        // البوصلة تقرأ ١٣١٫٢ شمال مغناطيسي، والانحراف في القاهرة ٤٫٦ شرقًا،
        // فالشمال الحقيقي ١٣٥٫٨ وهو اتجاه القبلة من القاهرة.
        val correctedHeading = QiblaCalculator.applyDeclination(131.2, 4.6)
        val correctedDeviation = QiblaCalculator.calculateDeviation(bearing, correctedHeading)
        assertTrue(
            "بعد التصحيح لازم تكون الفروق أقل من درجة",
            kotlin.math.abs(correctedDeviation) < 1.0
        )

        // بدون تصحيح تفضل البوصلة فرقها بقيمة الانحراف نفسه.
        val rawDeviation = QiblaCalculator.calculateDeviation(bearing, 131.2)
        assertTrue(
            "بدون تصحيح الفرق يقرب من ٤٫٦ درجة",
            kotlin.math.abs(rawDeviation) > 3.5
        )
    }

    @Test
    fun `custom adhan is selectable and never counted as a bundled recording`() {
        assertEquals(AdhanSound.CUSTOM, AdhanSound.fromId("custom"))
        assertTrue(AdhanSound.CUSTOM.isCustom)
        assertFalse(AdhanSound.CUSTOM.hasAudio)
        assertTrue(AdhanSound.selectable.none { it == AdhanSound.CUSTOM })
        assertTrue(AdhanSound.selectable.any { it == AdhanSound.SILENT })
        assertEquals(4, AdhanSound.selectable.size)
    }

    @Test
    fun `custom adhan file names keep a safe audio extension`() {
        assertEquals("mp3", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor("adhan.mp3"))
        assertEquals("m4a", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor("Fajr.ADHAN.M4A"))
        assertEquals("ogg", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor("rec.ogg"))
        // امتداد غير صوتي أو ملف بدون امتداد يرجع mp3
        assertEquals("mp3", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor("adhan.exe"))
        assertEquals("mp3", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor("adhan"))
        assertEquals("mp3", com.sihamalislam.quran.features.prayer.adhan.CustomAdhanStore.extensionFor(null))
    }

    @Test
    fun `adhan sounds resolve by id with mecca as default and silent without audio`() {
        assertEquals(AdhanSound.MECCA, AdhanSound.fromId(null))
        assertEquals(AdhanSound.MECCA, AdhanSound.fromId("not-a-sound"))
        assertEquals(AdhanSound.HARAM, AdhanSound.fromId("haram"))
        assertEquals(AdhanSound.RAMADAN, AdhanSound.fromId("ramadan"))
        assertEquals(AdhanSound.MECCA, AdhanSound.fromId("mecca"))
        assertTrue(AdhanSound.HARAM.hasAudio)
        assertFalse(AdhanSound.SILENT.hasAudio)
        assertEquals(4, AdhanSound.selectable.size)
    }
}
