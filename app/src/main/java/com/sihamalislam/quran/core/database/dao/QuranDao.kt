package com.sihamalislam.quran.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.sihamalislam.quran.core.database.entity.AudioDownloadEntity
import com.sihamalislam.quran.core.database.entity.AyahEntity
import com.sihamalislam.quran.core.database.entity.AyahHighlightEntity
import com.sihamalislam.quran.core.database.entity.AyahNoteEntity
import com.sihamalislam.quran.core.database.entity.BookmarkEntity
import com.sihamalislam.quran.core.database.entity.QuranIntegrityMetaEntity
import com.sihamalislam.quran.core.database.entity.SurahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuranDao {

    @Query("SELECT * FROM quran_integrity_meta WHERE id = 1")
    suspend fun getIntegrityMeta(): QuranIntegrityMetaEntity?

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    @Query("SELECT COUNT(*) FROM ayahs WHERE normalizedText != ''")
    suspend fun getIndexedAyahCount(): Int

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeAllSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurahByNumber(surahNumber: Int): SurahEntity?

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity>

    @Query(
        """
        SELECT a.*, s.nameArabic AS surahNameArabic
        FROM ayahs a
        INNER JOIN surahs s ON s.number = a.surahNumber
        WHERE (:surahNumber IS NULL OR a.surahNumber = :surahNumber)
          AND (:juzNumber IS NULL OR a.juz = :juzNumber)
          AND (
              a.normalizedText LIKE '%' || :tokenA || '%'
              OR a.normalizedTextCompact LIKE '%' || :tokenB || '%'
          )
        ORDER BY a.globalIndex ASC
        """
    )
    suspend fun searchAyahCandidates(
        tokenA: String,
        tokenB: String,
        surahNumber: Int?,
        juzNumber: Int?
    ): List<AyahSearchProjection>

    /**
     * نفس بحث [searchAyahCandidates] لكن مع سورة محددة.
     *
     * الصيغة `(:surahNumber IS NULL OR a.surahNumber = :surahNumber)` تمنع SQLite من استخدام
     * فهرس (surahNumber, ayahNumber) لأنه لا يعرف قيمة المعامل وقت التخطيط، فيصبح البحث مسحاً
     * كاملاً للجدول. هنا الشرط مكتوب مباشرة، فيستخدم الفهرس ثم يطبق باقي الشروط على النتائج.
     */
    @Query(
        """
        SELECT a.*, s.nameArabic AS surahNameArabic
        FROM ayahs a
        INNER JOIN surahs s ON s.number = a.surahNumber
        WHERE a.surahNumber = :surahNumber
          AND (:juzNumber IS NULL OR a.juz = :juzNumber)
          AND (
              a.normalizedText LIKE '%' || :tokenA || '%'
              OR a.normalizedTextCompact LIKE '%' || :tokenB || '%'
          )
        ORDER BY a.globalIndex ASC
        """
    )
    suspend fun searchAyahCandidatesInSurah(
        tokenA: String,
        tokenB: String,
        surahNumber: Int,
        juzNumber: Int?
    ): List<AyahSearchProjection>

    @Query(
        """
        SELECT a.juz AS juzNumber,
               a.surahNumber AS startSurah,
               a.ayahNumber AS startAyah,
               s.nameArabic AS startSurahName,
               a.page AS startPage
        FROM ayahs a
        INNER JOIN surahs s ON s.number = a.surahNumber
        WHERE a.globalIndex IN (
            SELECT MIN(globalIndex) FROM ayahs GROUP BY juz
        )
        ORDER BY a.juz ASC
        """
    )
    fun observeJuzIndex(): Flow<List<JuzProjection>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIntegrityMeta(meta: QuranIntegrityMetaEntity)

    @Query("DELETE FROM ayahs")
    suspend fun clearAyahs()

    @Query("DELETE FROM surahs")
    suspend fun clearSurahs()

    @Query("DELETE FROM quran_integrity_meta")
    suspend fun clearIntegrityMeta()

    @Transaction
    suspend fun replaceVerifiedQuranDataset(
        surahs: List<SurahEntity>,
        ayahs: List<AyahEntity>,
        meta: QuranIntegrityMetaEntity
    ) {
        clearAyahs()
        clearSurahs()
        clearIntegrityMeta()
        insertSurahs(surahs)
        insertAyahs(ayahs)
        insertIntegrityMeta(meta)
    }

    @Transaction
    suspend fun purgeCorruptedQuranDataset() {
        clearAyahs()
        clearSurahs()
        clearIntegrityMeta()
    }

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY createdAtMillis DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE surahNumber = :surahNumber")
    fun observeBookmarksForSurah(surahNumber: Int): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber LIMIT 1")
    suspend fun getBookmark(surahNumber: Int, ayahNumber: Int): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteBookmark(surahNumber: Int, ayahNumber: Int)

    // Notes
    @Query("SELECT * FROM ayah_notes WHERE surahNumber = :surahNumber")
    fun observeNotesForSurah(surahNumber: Int): Flow<List<AyahNoteEntity>>

    @Query("SELECT * FROM ayah_notes ORDER BY updatedAtMillis DESC")
    fun observeAllNotes(): Flow<List<AyahNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: AyahNoteEntity)

    @Query("DELETE FROM ayah_notes WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteNote(surahNumber: Int, ayahNumber: Int)

    // Highlights
    @Query("SELECT * FROM ayah_highlights WHERE surahNumber = :surahNumber")
    fun observeHighlightsForSurah(surahNumber: Int): Flow<List<AyahHighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHighlight(highlight: AyahHighlightEntity)

    @Query("DELETE FROM ayah_highlights WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun deleteHighlight(surahNumber: Int, ayahNumber: Int)

    // Audio Downloads
    @Query("SELECT * FROM audio_downloads ORDER BY surahNumber ASC")
    fun observeAllAudioDownloads(): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM audio_downloads WHERE reciterId = :reciterId ORDER BY surahNumber ASC")
    fun observeAudioDownloadsForReciter(reciterId: String): Flow<List<AudioDownloadEntity>>

    @Query("SELECT * FROM audio_downloads WHERE reciterId = :reciterId AND surahNumber = :surahNumber LIMIT 1")
    suspend fun getAudioDownload(reciterId: String, surahNumber: Int): AudioDownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioDownload(download: AudioDownloadEntity)

    @Query("DELETE FROM audio_downloads WHERE reciterId = :reciterId AND surahNumber = :surahNumber")
    suspend fun deleteAudioDownload(reciterId: String, surahNumber: Int)
}

data class JuzProjection(
    val juzNumber: Int,
    val startSurah: Int,
    val startAyah: Int,
    val startSurahName: String,
    val startPage: Int
)

data class AyahSearchProjection(
    val globalIndex: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val textUthmani: String,
    val normalizedText: String,
    val normalizedTextCompact: String,
    val juz: Int,
    val hizb: Int,
    val rubInHizb: Int,
    val page: Int,
    val isSajdah: Boolean,
    val sajdahType: String?,
    val pauseMarks: String,
    val surahNameArabic: String
)
