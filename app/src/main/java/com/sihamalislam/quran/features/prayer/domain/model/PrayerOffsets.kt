package com.sihamalislam.quran.features.prayer.domain.model

/**
 * تعديل يدوي بالدقائق لكل صلاة، يُضاف إلى الوقت المحسوب من المكتبة.
 * القيم محصورة بين [MIN_MINUTES] و [MAX_MINUTES] حتى لا يختل ترتيب المواقيت.
 */
data class PrayerOffsets(
    val fajr: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun forPrayer(prayer: PrayerType): Int = when (prayer) {
        PrayerType.FAJR -> fajr
        PrayerType.DHUHR -> dhuhr
        PrayerType.ASR -> asr
        PrayerType.MAGHRIB -> maghrib
        PrayerType.ISHA -> isha
        PrayerType.SUNRISE -> 0
    }

    fun withOffset(prayer: PrayerType, minutes: Int): PrayerOffsets {
        val value = clamp(minutes)
        return when (prayer) {
            PrayerType.FAJR -> copy(fajr = value)
            PrayerType.DHUHR -> copy(dhuhr = value)
            PrayerType.ASR -> copy(asr = value)
            PrayerType.MAGHRIB -> copy(maghrib = value)
            PrayerType.ISHA -> copy(isha = value)
            PrayerType.SUNRISE -> this
        }
    }

    val isDefault: Boolean
        get() = fajr == 0 && dhuhr == 0 && asr == 0 && maghrib == 0 && isha == 0

    companion object {
        const val MIN_MINUTES = -30
        const val MAX_MINUTES = 30

        fun clamp(minutes: Int): Int = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
    }
}
