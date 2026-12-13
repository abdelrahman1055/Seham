package com.sihamalislam.quran.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sihamalislam.quran.core.database.entity.MemorizationDailyLogEntity
import com.sihamalislam.quran.core.database.entity.MemorizationSegmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemorizationDao {

    @Query("SELECT * FROM memorization_segments ORDER BY nextReviewAtMillis ASC, createdAtMillis DESC")
    fun observeAllSegments(): Flow<List<MemorizationSegmentEntity>>

    @Query("SELECT * FROM memorization_segments ORDER BY nextReviewAtMillis ASC, createdAtMillis DESC")
    suspend fun getAllSegmentsOnce(): List<MemorizationSegmentEntity>

    @Query("SELECT * FROM memorization_segments WHERE id = :segmentId LIMIT 1")
    suspend fun getSegmentById(segmentId: Long): MemorizationSegmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSegment(segment: MemorizationSegmentEntity): Long

    @Update
    suspend fun updateSegment(segment: MemorizationSegmentEntity)

    @Query("DELETE FROM memorization_segments WHERE id = :segmentId")
    suspend fun deleteSegment(segmentId: Long)

    @Query("SELECT * FROM memorization_daily_logs ORDER BY dateEpochDay DESC")
    fun observeDailyLogs(): Flow<List<MemorizationDailyLogEntity>>

    @Query("SELECT * FROM memorization_daily_logs WHERE dateEpochDay = :dateEpochDay LIMIT 1")
    suspend fun getDailyLog(dateEpochDay: Long): MemorizationDailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: MemorizationDailyLogEntity)
}
