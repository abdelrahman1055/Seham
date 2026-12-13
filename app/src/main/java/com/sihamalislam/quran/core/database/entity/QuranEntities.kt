package com.sihamalislam.quran.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val transliteration: String,
    val revelationType: String,
    val ayahCount: Int,
    val startGlobalIndex: Int,
    val startPage: Int,
    val startJuz: Int
)

@Entity(
    tableName = "ayahs",
    indices = [
        Index(value = ["surahNumber", "ayahNumber"], unique = true),
        Index(value = ["juz"]),
        Index(value = ["page"]),
        Index(value = ["hizb"]),
        Index(value = ["normalizedText"]),
        Index(value = ["normalizedTextCompact"])
    ]
)
data class AyahEntity(
    @PrimaryKey val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val normalizedText: String = "",
    val normalizedTextCompact: String = "",
    val juz: Int,
    val hizb: Int,
    val rubInHizb: Int,
    val page: Int,
    val isSajdah: Boolean,
    val sajdahType: String?,
    val pauseMarks: String
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["surahNumber", "ayahNumber"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameArabic: String,
    val label: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "ayah_notes",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class AyahNoteEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val noteText: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "ayah_highlights",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class AyahHighlightEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val colorName: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "quran_integrity_meta")
data class QuranIntegrityMetaEntity(
    @PrimaryKey val id: Int = 1,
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

@Entity(
    tableName = "audio_downloads",
    primaryKeys = ["reciterId", "surahNumber"]
)
data class AudioDownloadEntity(
    val reciterId: String,
    val surahNumber: Int,
    val surahNameArabic: String,
    val totalAyahs: Int,
    val downloadedAyahs: Int,
    val totalBytes: Long,
    val status: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "memorization_segments",
    indices = [
        Index(value = ["surahNumber"]),
        Index(value = ["nextReviewAtMillis"])
    ]
)
data class MemorizationSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val surahNameArabic: String,
    val startAyah: Int,
    val endAyah: Int,
    val repetitionCount: Int,
    val srsLevel: Int,
    val nextReviewAtMillis: Long,
    val lastReviewedAtMillis: Long?,
    val isMemorized: Boolean,
    val correctReviewsCount: Int,
    val wrongReviewsCount: Int,
    val createdAtMillis: Long
)

@Entity(tableName = "memorization_daily_logs")
data class MemorizationDailyLogEntity(
    @PrimaryKey val dateEpochDay: Long,
    val memorizedAyahsCount: Int,
    val reviewedSegmentsCount: Int,
    val completedRepetitionsCount: Int,
    val updatedAtMillis: Long
)
