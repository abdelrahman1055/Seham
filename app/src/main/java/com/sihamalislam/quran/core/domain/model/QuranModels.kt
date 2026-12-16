package com.sihamalislam.quran.core.domain.model

enum class RevelationType(val arabicLabel: String) {
    MECCAN("مكية"),
    MEDINAN("مدنية")
}

enum class HighlightColor(val hex: Long, val arabicName: String) {
    GOLD(0x33D4AF37, "ذهبي"),
    EMERALD(0x2B2E7D5B, "زمردي"),
    ROSE(0x2BC86B6B, "وردي"),
    SKY(0x2B4A82B5, "سماوي");

    companion object {
        fun fromNameOrNull(name: String?): HighlightColor? =
            entries.firstOrNull { it.name == name }
    }
}

enum class ReadingThemeMode(val arabicLabel: String) {
    SYSTEM("النظام"),
    LIGHT("فاتح"),
    DARK("داكن"),
    WARM_NIGHT("ليلي دافئ")
}

enum class ReadingFontSizePreset(val sizeSp: Float, val arabicLabel: String) {
    SMALL(22f, "صغير"),
    MEDIUM(26f, "متوسط"),
    LARGE(32f, "كبير");

    companion object {
        fun fromSizeSp(sizeSp: Float): ReadingFontSizePreset = when {
            sizeSp <= 23.5f -> SMALL
            sizeSp >= 29.5f -> LARGE
            else -> MEDIUM
        }
    }
}

enum class ReadingDisplayMode(val arabicLabel: String) {
    MODERN("القراءة الحديثة"),
    MADINAH_MUSHAF("مصحف المدينة")
}

data class Surah(
    val number: Int,
    val nameArabic: String,
    val transliteration: String = "",
    val revelationType: RevelationType = RevelationType.MECCAN,
    val ayahCount: Int,
    val startGlobalIndex: Int = 1,
    val startPage: Int = 1,
    val startJuz: Int = 1
)

data class Ayah(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val juz: Int,
    val hizb: Int,
    val rubInHizb: Int,
    val page: Int,
    val isSajdah: Boolean,
    val sajdahType: String?,
    val pauseMarks: String
)

data class JuzInfo(
    val juzNumber: Int,
    val startSurah: Int,
    val startAyah: Int,
    val startSurahName: String,
    val startPage: Int
)

data class Bookmark(
    val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameArabic: String,
    val label: String,
    val createdAtMillis: Long
)

data class AyahNote(
    val surahNumber: Int,
    val ayahNumber: Int,
    val noteText: String,
    val updatedAtMillis: Long
)

data class AyahHighlight(
    val surahNumber: Int,
    val ayahNumber: Int,
    val color: HighlightColor,
    val updatedAtMillis: Long
)

data class ReadingPosition(
    val surahNumber: Int = 1,
    val ayahNumber: Int = 1,
    val scrollOffset: Int = 0,
    val updatedAtMillis: Long = 0L
)

data class RecentReadingPosition(
    val surahNumber: Int,
    val ayahNumber: Int,
    val updatedAtMillis: Long
)

enum class AppLanguage(val arabicLabel: String, val englishLabel: String) {
    ARABIC_EG("العربية (مصري)", "Arabic (Egyptian)"),
    ENGLISH("English", "English")
}

enum class AyahHideLevel(val arabicLabel: String, val englishLabel: String) {
    FULL("الآية كاملة", "Full Ayah"),
    HIDDEN_WORDS("كلمات مخفية", "Hidden Words"),
    FIRST_WORD_ONLY("أول الآية بس", "First Word Only"),
    COMPLETELY_HIDDEN("مفيش حاجة", "Fully Hidden")
}

data class DailyWirdHistoryEntry(
    val dateEpochDay: Long,
    val completedPages: Int,
    val targetPages: Int
)

data class ReadingPreferences(
    val position: ReadingPosition = ReadingPosition(),
    val recentPositions: List<RecentReadingPosition> = emptyList(),
    val fontSizeSp: Float = ReadingFontSizePreset.MEDIUM.sizeSp,
    val lineSpacingMultiplier: Float = 1.9f,
    val themeMode: ReadingThemeMode = ReadingThemeMode.SYSTEM,
    val displayMode: ReadingDisplayMode = ReadingDisplayMode.MODERN,
    val keepScreenOn: Boolean = true,
    val dailyWirdTargetPages: Int = 4,
    val dailyWirdCompletedPages: Int = 0,
    val lastWirdEpochDay: Long = 0L,
    val wirdHistory: List<DailyWirdHistoryEntry> = emptyList(),
    val memorizedSurahsCount: Int = 0,
    val appLanguage: AppLanguage = AppLanguage.ARABIC_EG,
    val memorizationReminderEnabled: Boolean = false,
    val memorizationReminderHour: Int = 20,
    val memorizationReminderMinute: Int = 0,
    val tapToPlayAyahEnabled: Boolean = true
) {
    val hasSavedPosition: Boolean
        get() = position.updatedAtMillis > 0L

    val fontSizePreset: ReadingFontSizePreset
        get() = ReadingFontSizePreset.fromSizeSp(fontSizeSp)
}

data class QuranDatasetMeta(
    val databaseVersion: Int,
    val sourceName: String,
    val sourceUrl: String,
    val retrievedAtUtc: String,
    val verifiedAtUtc: String,
    val sha256Uthmani: String,
    val sha256Metadata: String,
    val surahCount: Int,
    val ayahCount: Int,
    val numberingSystem: String
)

data class QuranIntegrityFailure(
    val code: String,
    val messageArabic: String,
    val technicalDetail: String
)

sealed interface QuranIntegrityState {
    data object Loading : QuranIntegrityState
    data class Verified(val meta: QuranDatasetMeta) : QuranIntegrityState
    data class Failed(val failure: QuranIntegrityFailure) : QuranIntegrityState
}

data class QuranSearchResult(
    val ayah: Ayah,
    val surahNameArabic: String
)

data class Reciter(
    val id: String,
    val nameArabic: String,
    val styleArabic: String,
    val baseUrl: String
)

enum class RepeatModeOption(val arabicLabel: String) {
    NONE("بدون تكرار"),
    SINGLE_AYAH("تكرار الآية"),
    AYAH_RANGE("تكرار مجموعة آيات")
}

enum class DownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED
}

data class SurahAudioDownload(
    val reciterId: String,
    val surahNumber: Int,
    val surahNameArabic: String,
    val totalAyahs: Int,
    val downloadedAyahs: Int,
    val totalBytes: Long,
    val status: DownloadStatus
)

data class MemorizationSegment(
    val id: Long = 0,
    val surahNumber: Int,
    val surahNameArabic: String,
    val startAyah: Int,
    val endAyah: Int,
    val repetitionCount: Int = 3,
    val srsLevel: Int = 0,
    val nextReviewAtMillis: Long,
    val lastReviewedAtMillis: Long? = null,
    val isMemorized: Boolean = false,
    val correctReviewsCount: Int = 0,
    val wrongReviewsCount: Int = 0,
    val createdAtMillis: Long
) {
    val ayahSpanCount: Int
        get() = (endAyah - startAyah + 1).coerceAtLeast(1)
}

data class MemorizationDailyLog(
    val dateEpochDay: Long,
    val memorizedAyahsCount: Int,
    val reviewedSegmentsCount: Int,
    val completedRepetitionsCount: Int,
    val updatedAtMillis: Long
)

data class MemorizationSummary(
    val memorizedAyahsCount: Int = 0,
    val dueForReviewAyahsCount: Int = 0,
    val dueForReviewSegmentsCount: Int = 0,
    val totalSegmentsCount: Int = 0
)

