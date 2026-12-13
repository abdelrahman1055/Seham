package com.sihamalislam.quran.features.memorization.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

data class ReviewTransition(
    val nextLevel: Int,
    val intervalDays: Int,
    val nextReviewAtMillis: Long
)

object SpacedRepetitionScheduler {
    // 1 day -> 3 days -> 7 days (1 week) -> 30 days (1 month)
    val INTERVAL_DAYS = listOf(1, 3, 7, 30)

    fun intervalDaysForLevel(level: Int): Int {
        val clamped = level.coerceIn(0, INTERVAL_DAYS.lastIndex)
        return INTERVAL_DAYS[clamped]
    }

    fun initialReviewAtMillis(nowMillis: Long): Long {
        return nowMillis + TimeUnit.DAYS.toMillis(INTERVAL_DAYS[0].toLong())
    }

    fun computeNextReview(
        currentLevel: Int,
        isCorrect: Boolean,
        nowMillis: Long
    ): ReviewTransition {
        val clampedCurrent = currentLevel.coerceIn(0, INTERVAL_DAYS.lastIndex)
        val nextLevel = if (isCorrect) {
            (clampedCurrent + 1).coerceAtMost(INTERVAL_DAYS.lastIndex)
        } else {
            (clampedCurrent - 1).coerceAtLeast(0)
        }
        val days = INTERVAL_DAYS[nextLevel]
        return ReviewTransition(
            nextLevel = nextLevel,
            intervalDays = days,
            nextReviewAtMillis = nowMillis + TimeUnit.DAYS.toMillis(days.toLong())
        )
    }

    fun endOfTodayMillis(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
    }

    fun epochDay(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        return LocalDate.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId).toEpochDay()
    }
}
