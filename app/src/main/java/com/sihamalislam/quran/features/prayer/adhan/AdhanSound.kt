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
    SILENT("silent", "بدون صوت (إشعار فقط)", "Silent (notification only)", 0),
    CUSTOM("custom", "أذان من جهازك", "Adhan from your phone", 0);

    /** تسجيل مضمّن داخل التطبيق. */
    val hasAudio: Boolean
        get() = rawResId != 0

    /** ملف اختاره المستخدم من جهازه، يُشغَّل من مساحة التطبيق. */
    val isCustom: Boolean
        get() = this == CUSTOM

    companion object {
        /** الأنضف في القياس: أقل أرضية دوشة وأكبر مدى ديناميكي من التسجيلات الثلاثة. */
        val DEFAULT: AdhanSound = MECCA

        fun fromId(id: String?): AdhanSound =
            entries.firstOrNull { it.id == id } ?: DEFAULT

        /** التسجيلات المضمّنة فقط؛ "من جهازك" له صفّه الخاص في الواجهة. */
        val selectable: List<AdhanSound> = entries.filter { it != CUSTOM }
    }
}
