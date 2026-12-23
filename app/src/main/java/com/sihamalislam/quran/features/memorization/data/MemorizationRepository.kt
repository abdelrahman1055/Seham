package com.sihamalislam.quran.features.memorization.data

import com.sihamalislam.quran.core.database.dao.MemorizationDao
import com.sihamalislam.quran.core.database.entity.MemorizationDailyLogEntity
import com.sihamalislam.quran.core.database.entity.MemorizationSegmentEntity
import com.sihamalislam.quran.core.domain.model.MemorizationDailyLog
import com.sihamalislam.quran.core.domain.model.MemorizationSegment
import com.sihamalislam.quran.core.domain.model.MemorizationSummary
import com.sihamalislam.quran.features.memorization.domain.SpacedRepetitionScheduler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MemorizationRepository(
    private val memorizationDao: MemorizationDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    fun observeAllSegments(): Flow<List<MemorizationSegment>> =
        memorizationDao.observeAllSegments().map { list -> list.map { it.toDomain() } }

    fun observeDailyLogs(): Flow<List<MemorizationDailyLog>> =
        memorizationDao.observeDailyLogs().map { list -> list.map { it.toDomain() } }

    fun observeSummary(): Flow<MemorizationSummary> =
        memorizationDao.observeAllSegments().map { entities ->
            computeSummary(entities, clock())
        }

    /**
     * Builds the same summary [observeSummary] produces, from a list of segments a caller
     * already holds. This lets a screen that already observes every segment reuse that one
     * load instead of running the same table query a second time.
     */
    fun summarizeSegments(segments: List<MemorizationSegment>, nowMillis: Long): MemorizationSummary =
        summarize(segments.map { it.toSpan() }, nowMillis)

    suspend fun getSummaryOnce(): MemorizationSummary = withContext(ioDispatcher) {
        val entities = memorizationDao.getAllSegmentsOnce()
        computeSummary(entities, clock())
    }

    suspend fun createSegment(
        surahNumber: Int,
        surahNameArabic: String,
        startAyah: Int,
        endAyah: Int,
        repetitionCount: Int
    ): Long = withContext(ioDispatcher) {
        val now = clock()
        val safeStart = startAyah.coerceAtLeast(1)
        val safeEnd = endAyah.coerceAtLeast(safeStart)
        val safeRep = if (repetitionCount in listOf(3, 5, 7)) repetitionCount else 3

        memorizationDao.insertSegment(
            MemorizationSegmentEntity(
                surahNumber = surahNumber,
                surahNameArabic = surahNameArabic,
                startAyah = safeStart,
                endAyah = safeEnd,
                repetitionCount = safeRep,
                srsLevel = 0,
                nextReviewAtMillis = SpacedRepetitionScheduler.initialReviewAtMillis(now),
                lastReviewedAtMillis = null,
                isMemorized = false,
                correctReviewsCount = 0,
                wrongReviewsCount = 0,
                createdAtMillis = now
            )
        )
    }

    suspend fun markSegmentMemorized(segmentId: Long) = withContext(ioDispatcher) {
        val entity = memorizationDao.getSegmentById(segmentId) ?: return@withContext
        val now = clock()
        val updated = entity.copy(
            isMemorized = true,
            srsLevel = 0,
            nextReviewAtMillis = SpacedRepetitionScheduler.initialReviewAtMillis(now),
            lastReviewedAtMillis = now
        )
        memorizationDao.updateSegment(updated)

        val ayahCount = (entity.endAyah - entity.startAyah + 1).coerceAtLeast(1)
        recordDailyProgress(
            nowMillis = now,
            addedMemorizedAyahs = if (entity.isMemorized) 0 else ayahCount,
            addedReviewedSegments = 0,
            addedRepetitions = entity.repetitionCount * ayahCount
        )
    }

    suspend fun recordTalqeenRepetition(repetitionsAdded: Int = 1) = withContext(ioDispatcher) {
        recordDailyProgress(
            nowMillis = clock(),
            addedMemorizedAyahs = 0,
            addedReviewedSegments = 0,
            addedRepetitions = repetitionsAdded
        )
    }

    suspend fun submitReviewAnswer(segmentId: Long, isCorrect: Boolean): MemorizationSegment? =
        withContext(ioDispatcher) {
            val entity = memorizationDao.getSegmentById(segmentId) ?: return@withContext null
            val now = clock()
            val transition = SpacedRepetitionScheduler.computeNextReview(
                currentLevel = entity.srsLevel,
                isCorrect = isCorrect,
                nowMillis = now
            )
            val updated = entity.copy(
                isMemorized = true,
                srsLevel = transition.nextLevel,
                nextReviewAtMillis = transition.nextReviewAtMillis,
                lastReviewedAtMillis = now,
                correctReviewsCount = entity.correctReviewsCount + if (isCorrect) 1 else 0,
                wrongReviewsCount = entity.wrongReviewsCount + if (!isCorrect) 1 else 0
            )
            memorizationDao.updateSegment(updated)

            recordDailyProgress(
                nowMillis = now,
                addedMemorizedAyahs = 0,
                addedReviewedSegments = 1,
                addedRepetitions = 0
            )
            updated.toDomain()
        }

    suspend fun deleteSegment(segmentId: Long) = withContext(ioDispatcher) {
        memorizationDao.deleteSegment(segmentId)
    }

    private suspend fun recordDailyProgress(
        nowMillis: Long,
        addedMemorizedAyahs: Int,
        addedReviewedSegments: Int,
        addedRepetitions: Int
    ) {
        val epochDay = SpacedRepetitionScheduler.epochDay(nowMillis)
        val existing = memorizationDao.getDailyLog(epochDay)
        val updated = if (existing == null) {
            MemorizationDailyLogEntity(
                dateEpochDay = epochDay,
                memorizedAyahsCount = addedMemorizedAyahs.coerceAtLeast(0),
                reviewedSegmentsCount = addedReviewedSegments.coerceAtLeast(0),
                completedRepetitionsCount = addedRepetitions.coerceAtLeast(0),
                updatedAtMillis = nowMillis
            )
        } else {
            existing.copy(
                memorizedAyahsCount = existing.memorizedAyahsCount + addedMemorizedAyahs.coerceAtLeast(0),
                reviewedSegmentsCount = existing.reviewedSegmentsCount + addedReviewedSegments.coerceAtLeast(0),
                completedRepetitionsCount = existing.completedRepetitionsCount + addedRepetitions.coerceAtLeast(0),
                updatedAtMillis = nowMillis
            )
        }
        memorizationDao.upsertDailyLog(updated)
    }

    private fun computeSummary(
        entities: List<MemorizationSegmentEntity>,
        nowMillis: Long
    ): MemorizationSummary = summarize(entities.map { it.toSpan() }, nowMillis)

    private data class SegmentSpan(
        val surahNumber: Int,
        val startAyah: Int,
        val endAyah: Int,
        val isMemorized: Boolean,
        val nextReviewAtMillis: Long
    )

    private fun MemorizationSegmentEntity.toSpan() = SegmentSpan(
        surahNumber = surahNumber,
        startAyah = startAyah,
        endAyah = endAyah,
        isMemorized = isMemorized,
        nextReviewAtMillis = nextReviewAtMillis
    )

    private fun MemorizationSegment.toSpan() = SegmentSpan(
        surahNumber = surahNumber,
        startAyah = startAyah,
        endAyah = endAyah,
        isMemorized = isMemorized,
        nextReviewAtMillis = nextReviewAtMillis
    )

    private fun summarize(
        spans: List<SegmentSpan>,
        nowMillis: Long
    ): MemorizationSummary {
        val endOfToday = SpacedRepetitionScheduler.endOfTodayMillis(nowMillis)
        val memorizedAyahKeys = HashSet<Long>()
        val dueAyahKeys = HashSet<Long>()
        var dueSegments = 0

        for (seg in spans) {
            if (!seg.isMemorized) continue
            for (ayah in seg.startAyah..seg.endAyah) {
                val key = (seg.surahNumber.toLong() shl 16) or ayah.toLong()
                memorizedAyahKeys.add(key)
            }
            if (seg.nextReviewAtMillis <= endOfToday) {
                dueSegments++
                for (ayah in seg.startAyah..seg.endAyah) {
                    val key = (seg.surahNumber.toLong() shl 16) or ayah.toLong()
                    dueAyahKeys.add(key)
                }
            }
        }

        return MemorizationSummary(
            memorizedAyahsCount = memorizedAyahKeys.size,
            dueForReviewAyahsCount = dueAyahKeys.size,
            dueForReviewSegmentsCount = dueSegments,
            totalSegmentsCount = spans.size
        )
    }
}

private fun MemorizationSegmentEntity.toDomain() = MemorizationSegment(
    id = id,
    surahNumber = surahNumber,
    surahNameArabic = surahNameArabic,
    startAyah = startAyah,
    endAyah = endAyah,
    repetitionCount = repetitionCount,
    srsLevel = srsLevel,
    nextReviewAtMillis = nextReviewAtMillis,
    lastReviewedAtMillis = lastReviewedAtMillis,
    isMemorized = isMemorized,
    correctReviewsCount = correctReviewsCount,
    wrongReviewsCount = wrongReviewsCount,
    createdAtMillis = createdAtMillis
)

private fun MemorizationDailyLogEntity.toDomain() = MemorizationDailyLog(
    dateEpochDay = dateEpochDay,
    memorizedAyahsCount = memorizedAyahsCount,
    reviewedSegmentsCount = reviewedSegmentsCount,
    completedRepetitionsCount = completedRepetitionsCount,
    updatedAtMillis = updatedAtMillis
)
