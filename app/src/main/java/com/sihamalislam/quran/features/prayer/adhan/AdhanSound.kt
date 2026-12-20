package com.sihamalislam.quran.features.prayer.adhan

import com.example.R

/**
 * تسجيلات الأذان المضمّنة داخل التطبيق، وكلها بترخيص يسمح بإعادة التوزيع.
 * التفاصيل والمصادر في assets/licenses/adhan_audio.txt.
 */
enum class AdhanSound(
    val id: String,
    val arabicName: String,
    val englishName: String,
    val rawResId: Int
) {
    HARAM("haram", "أذان الحرم المكي (المغرب)", "Makkah Haram adhan (Maghrib)", R.raw.adhan_haram),
    MECCA("mecca", "أذان المسجد الحرام ٢٠١٣", "Makkah Grand Mosque adhan (2013)", R.raw.adhan_mecca),
    RAMADAN("ramadan", "أذان رمضان (تسجيل ميداني)", "Ramadan adhan (field recording)", R.raw.adhan_ramadan),
    SILENT("silent", "بدون صوت (إشعار فقط)", "Silent (notification only)", 0);

    val hasAudio: Boolean
        get() = rawResId != 0

    companion object {
        val DEFAULT: AdhanSound = HARAM

        fun fromId(id: String?): AdhanSound =
            entries.firstOrNull { it.id == id } ?: DEFAULT

        val selectable: List<AdhanSound> = entries.toList()
    }
}
