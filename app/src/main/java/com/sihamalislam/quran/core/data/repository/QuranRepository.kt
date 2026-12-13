package com.sihamalislam.quran.core.data.repository

import com.sihamalislam.quran.core.data.integrity.QuranIntegrityVerifier
import com.sihamalislam.quran.core.data.integrity.VerificationOutcome
import com.sihamalislam.quran.core.data.search.ArabicTextNormalizer
import com.sihamalislam.quran.core.database.dao.QuranDao
import com.sihamalislam.quran.core.database.entity.AyahEntity
import com.sihamalislam.quran.core.database.entity.AyahHighlightEntity
import com.sihamalislam.quran.core.database.entity.AyahNoteEntity
import com.sihamalislam.quran.core.database.entity.BookmarkEntity
import com.sihamalislam.quran.core.database.entity.QuranIntegrityMetaEntity
import com.sihamalislam.quran.core.database.entity.SurahEntity
import com.sihamalislam.quran.core.domain.model.Ayah
import com.sihamalislam.quran.core.domain.model.AyahHighlight
import com.sihamalislam.quran.core.domain.model.AyahNote
import com.sihamalislam.quran.core.domain.model.Bookmark
import com.sihamalislam.quran.core.domain.model.HighlightColor
import com.sihamalislam.quran.core.domain.model.JuzInfo
import com.sihamalislam.quran.core.domain.model.QuranDatasetMeta
import com.sihamalislam.quran.core.domain.model.QuranIntegrityState
import com.sihamalislam.quran.core.domain.model.QuranSearchResult
import com.sihamalislam.quran.core.domain.model.RevelationType
import com.sihamalislam.quran.core.domain.model.Surah
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class QuranRepository(
    private val quranDao: QuranDao,
    private val verifier: QuranIntegrityVerifier,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val initMutex = Mutex()
    private val _integrityState = MutableStateFlow<QuranIntegrityState>(QuranIntegrityState.Loading)
    val integrityState: StateFlow<QuranIntegrityState> = _integrityState.asStateFlow()

    suspend fun initializeAndVerify(): QuranIntegrityState = initMutex.withLock {
        withContext(ioDispatcher) {
            _integrityState.value = QuranIntegrityState.Loading

            // Always verify bundled asset checksums and counts before trusting local data.
            when (val outcome = verifier.verifyAndParse()) {
                is VerificationOutcome.Failure -> {
                    quranDao.purgeCorruptedQuranDataset()
                    val failed = QuranIntegrityState.Failed(outcome.failure)
                    _integrityState.value = failed
                    failed
                }
                is VerificationOutcome.Success -> {
                    val existingMeta = quranDao.getIntegrityMeta()
                    val existingSurahs = quranDao.getSurahCount()
                    val existingAyahs = quranDao.getAyahCount()
                    val indexedAyahs = quranDao.getIndexedAyahCount()

                    val dbValid = existingMeta != null &&
                        existingSurahs == QuranIntegrityVerifier.EXPECTED_SURAH_COUNT &&
                        existingAyahs == QuranIntegrityVerifier.EXPECTED_AYAH_COUNT &&
                        indexedAyahs == QuranIntegrityVerifier.EXPECTED_AYAH_COUNT &&
                        existingMeta.databaseVersion == outcome.meta.databaseVersion &&
                        existingMeta.sha256Uthmani == outcome.meta.sha256Uthmani &&
                        existingMeta.sha256Metadata == outcome.meta.sha256Metadata

                    if (!dbValid) {
                        quranDao.replaceVerifiedQuranDataset(
                            surahs = outcome.surahs,
                            ayahs = outcome.ayahs,
                            meta = outcome.meta
                        )
                    }

                    val finalMeta = quranDao.getIntegrityMeta() ?: outcome.meta
                    val verified = QuranIntegrityState.Verified(finalMeta.toDomain())
                    _integrityState.value = verified
                    verified
                }
            }
        }
    }

    fun observeSurahs(): Flow<List<Surah>> =
        quranDao.observeAllSurahs().map { list -> list.map { it.toDomain() } }

    fun observeJuzIndex(): Flow<List<JuzInfo>> =
        quranDao.observeJuzIndex().map { list ->
            list.map {
                JuzInfo(
                    juzNumber = it.juzNumber,
                    startSurah = it.startSurah,
                    startAyah = it.startAyah,
                    startSurahName = it.startSurahName,
                    startPage = it.startPage
                )
            }
        }

    fun observeAyahsForSurah(surahNumber: Int): Flow<List<Ayah>> =
        quranDao.observeAyahsBySurah(surahNumber).map { list -> list.map { it.toDomain() } }

    suspend fun getSurah(surahNumber: Int): Surah? = withContext(ioDispatcher) {
        quranDao.getSurahByNumber(surahNumber)?.toDomain()
    }

    suspend fun getAyahsForSurahOnce(surahNumber: Int): List<Ayah> = withContext(ioDispatcher) {
        quranDao.getAyahsBySurahOnce(surahNumber).map { it.toDomain() }
    }

    suspend fun searchAyahs(
        rawQuery: String,
        surahFilter: Int? = null,
        juzFilter: Int? = null
    ): List<QuranSearchResult> = withContext(ioDispatcher) {
        val token = ArabicTextNormalizer.extractSqlTokenForPreFilter(rawQuery)
        if (token.isBlank()) return@withContext emptyList()

        val candidates = quranDao.searchAyahCandidates(
            tokenA = token,
            tokenB = token,
            surahNumber = surahFilter,
            juzNumber = juzFilter
        )

        candidates
            .asSequence()
            .filter { row ->
                ArabicTextNormalizer.matches(
                    normalizedWithAlif = row.normalizedText,
                    normalizedCompact = row.normalizedTextCompact,
                    rawQuery = rawQuery
                )
            }
            .map { row ->
                QuranSearchResult(
                    ayah = Ayah(
                        globalIndex = row.globalIndex,
                        surahNumber = row.surahNumber,
                        ayahNumber = row.ayahNumber,
                        textUthmani = row.textUthmani,
                        juz = row.juz,
                        hizb = row.hizb,
                        rubInHizb = row.rubInHizb,
                        page = row.page,
                        isSajdah = row.isSajdah,
                        sajdahType = row.sajdahType,
                        pauseMarks = row.pauseMarks
                    ),
                    surahNameArabic = row.surahNameArabic
                )
            }
            .toList()
    }

    suspend fun getAyahsForSurahOnce(surahNumber: Int): List<Ayah> = withContext(ioDispatcher) {
        quranDao.getAyahsBySurahOnce(surahNumber).map { it.toDomain() }
    }

    suspend fun searchAyahs(
        rawQuery: String,
        surahFilter: Int? = null,
        juzFilter: Int? = null
    ): List<QuranSearchResult> = withContext(ioDispatcher) {
        val token = ArabicTextNormalizer.extractSqlTokenForPreFilter(rawQuery)
        if (token.isBlank()) return@withContext emptyList()

        val candidates = quranDao.searchAyahCandidates(
            tokenA = token,
            tokenB = token,
            surahNumber = surahFilter,
            juzNumber = juzFilter
        )

        candidates
            .asSequence()
            .filter { row ->
                ArabicTextNormalizer.matches(
                    normalizedWithAlif = row.normalizedText,
                    normalizedCompact = row.normalizedTextCompact,
                    rawQuery = rawQuery
                )
            }
            .map { row ->
                QuranSearchResult(
                    ayah = Ayah(
                        globalIndex = row.globalIndex,
                        surahNumber = row.surahNumber,
                        ayahNumber = row.ayahNumber,
                        textUthmani = row.textUthmani,
                        juz = row.juz,
                        hizb = row.hizb,
                        rubInHizb = row.rubInHizb,
                        page = row.page,
                        isSajdah = row.isSajdah,
                        sajdahType = row.sajdahType,
                        pauseMarks = row.pauseMarks
                    ),
                    surahNameArabic = row.surahNameArabic
                )
            }
            .toList()
    }

    fun observeAllBookmarks(): Flow<List<Bookmark>> =
        quranDao.observeAllBookmarks().map { list -> list.map { it.toDomain() } }

    fun observeBookmarksForSurah(surahNumber: Int): Flow<List<Bookmark>> =
        quranDao.observeBookmarksForSurah(surahNumber).map { list -> list.map { it.toDomain() } }

    suspend fun toggleBookmark(
        surahNumber: Int,
        ayahNumber: Int,
        surahNameArabic: String
    ): Boolean = withContext(ioDispatcher) {
        val existing = quranDao.getBookmark(surahNumber, ayahNumber)
        if (existing != null) {
            quranDao.deleteBookmark(surahNumber, ayahNumber)
            false
        } else {
            quranDao.upsertBookmark(
                BookmarkEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    surahNameArabic = surahNameArabic,
                    label = "سورة $surahNameArabic - آية $ayahNumber",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            true
        }
    }

    fun observeNotesForSurah(surahNumber: Int): Flow<Map<Int, AyahNote>> =
        quranDao.observeNotesForSurah(surahNumber).map { notes ->
            notes.associate { it.ayahNumber to it.toDomain() }
        }

    suspend fun saveNote(surahNumber: Int, ayahNumber: Int, noteText: String) = withContext(ioDispatcher) {
        val trimmed = noteText.trim()
        if (trimmed.isEmpty()) {
            quranDao.deleteNote(surahNumber, ayahNumber)
        } else {
            quranDao.upsertNote(
                AyahNoteEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    noteText = trimmed,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun observeHighlightsForSurah(surahNumber: Int): Flow<Map<Int, AyahHighlight>> =
        quranDao.observeHighlightsForSurah(surahNumber).map { items ->
            items.mapNotNull { entity ->
                val color = HighlightColor.fromNameOrNull(entity.colorName) ?: return@mapNotNull null
                entity.ayahNumber to AyahHighlight(
                    surahNumber = entity.surahNumber,
                    ayahNumber = entity.ayahNumber,
                    color = color,
                    updatedAtMillis = entity.updatedAtMillis
                )
            }.toMap()
        }

    suspend fun setHighlight(
        surahNumber: Int,
        ayahNumber: Int,
        color: HighlightColor?
    ) = withContext(ioDispatcher) {
        if (color == null) {
            quranDao.deleteHighlight(surahNumber, ayahNumber)
        } else {
            quranDao.upsertHighlight(
                AyahHighlightEntity(
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    colorName = color.name,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}

private fun SurahEntity.toDomain() = Surah(
    number = number,
    nameArabic = nameArabic,
    transliteration = transliteration,
    revelationType = if (revelationType == RevelationType.MEDINAN.name) {
        RevelationType.MEDINAN
    } else {
        RevelationType.MECCAN
    },
    ayahCount = ayahCount,
    startGlobalIndex = startGlobalIndex,
    startPage = startPage,
    startJuz = startJuz
)

private fun AyahEntity.toDomain() = Ayah(
    globalIndex = globalIndex,
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    textUthmani = textUthmani,
    juz = juz,
    hizb = hizb,
    rubInHizb = rubInHizb,
    page = page,
    isSajdah = isSajdah,
    sajdahType = sajdahType,
    pauseMarks = pauseMarks
)

private fun BookmarkEntity.toDomain() = Bookmark(
    id = id,
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    surahNameArabic = surahNameArabic,
    label = label,
    createdAtMillis = createdAtMillis
)

private fun AyahNoteEntity.toDomain() = AyahNote(
    surahNumber = surahNumber,
    ayahNumber = ayahNumber,
    noteText = noteText,
    updatedAtMillis = updatedAtMillis
)

private fun QuranIntegrityMetaEntity.toDomain() = QuranDatasetMeta(
    databaseVersion = databaseVersion,
    sourceName = sourceName,
    sourceUrl = sourceUrl,
    retrievedAtUtc = retrievedAtUtc,
    verifiedAtUtc = verifiedAtUtc,
    sha256Uthmani = sha256Uthmani,
    sha256Metadata = sha256Metadata,
    surahCount = surahCount,
    ayahCount = ayahCount,
    numberingSystem = numberingSystem
)
