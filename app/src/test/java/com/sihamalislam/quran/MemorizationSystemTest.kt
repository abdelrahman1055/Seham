package com.sihamalislam.quran

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.sihamalislam.quran.core.database.SihamDatabase
import com.sihamalislam.quran.core.domain.model.AyahHideLevel
import com.sihamalislam.quran.features.memorization.data.MemorizationRepository
import com.sihamalislam.quran.features.memorization.domain.AyahHidingFormatter
import com.sihamalislam.quran.features.memorization.domain.SpacedRepetitionScheduler
import com.sihamalislam.quran.features.memorization.notification.MemorizationReminderScheduler
import com.sihamalislam.quran.features.memorization.notification.MemorizationReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MemorizationSystemTest {

    @Test
    fun `four hide levels format uthmani ayah accurately`() {
        val sample = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"

        val full = AyahHidingFormatter.format(sample, AyahHideLevel.FULL)
        val hiddenWords = AyahHidingFormatter.format(sample, AyahHideLevel.HIDDEN_WORDS)
        val firstWord = AyahHidingFormatter.format(sample, AyahHideLevel.FIRST_WORD_ONLY)
        val completelyHidden = AyahHidingFormatter.format(sample, AyahHideLevel.COMPLETELY_HIDDEN)

        assertEquals(sample, full)
        assertTrue(hiddenWords.contains("بِسْمِ"))
        assertTrue(hiddenWords.contains("____"))
        assertEquals("بِسْمِ ...", firstWord)
        assertFalse(completelyHidden.contains("بِسْمِ"))
        assertFalse(completelyHidden.contains("ٱللَّهِ"))
    }

    @Test
    fun `spaced repetition progresses 1d 3d 7d 30d on correct and steps down on wrong`() {
        val baseTime = 1_700_000_000_000L

        val lvl1 = SpacedRepetitionScheduler.computeNextReview(0, isCorrect = true, nowMillis = baseTime)
        assertEquals(1, lvl1.nextLevel)
        assertEquals(3, lvl1.intervalDays)
        assertEquals(baseTime + TimeUnit.DAYS.toMillis(3), lvl1.nextReviewAtMillis)

        val lvl2 = SpacedRepetitionScheduler.computeNextReview(lvl1.nextLevel, isCorrect = true, nowMillis = baseTime)
        assertEquals(2, lvl2.nextLevel)
        assertEquals(7, lvl2.intervalDays)

        val lvl3 = SpacedRepetitionScheduler.computeNextReview(lvl2.nextLevel, isCorrect = true, nowMillis = baseTime)
        assertEquals(3, lvl3.nextLevel)
        assertEquals(30, lvl3.intervalDays)

        // Wrong answer steps down one level
        val stepDown = SpacedRepetitionScheduler.computeNextReview(lvl3.nextLevel, isCorrect = false, nowMillis = baseTime)
        assertEquals(2, stepDown.nextLevel)
        assertEquals(7, stepDown.intervalDays)

        val stepDownAgain = SpacedRepetitionScheduler.computeNextReview(1, isCorrect = false, nowMillis = baseTime)
        assertEquals(0, stepDownAgain.nextLevel)
        assertEquals(1, stepDownAgain.intervalDays)
    }

    @Test
    fun `memorization segments reviews and daily logs persist across database reopen`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_mem_persist_${System.nanoTime()}.db"
        var now = 1_700_000_000_000L

        val db1 = Room.databaseBuilder(context, SihamDatabase::class.java, dbName)
            .addMigrations(SihamDatabase.MIGRATION_1_2, SihamDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        val repo1 = MemorizationRepository(
            memorizationDao = db1.memorizationDao(),
            ioDispatcher = Dispatchers.Unconfined,
            clock = { now }
        )

        val segId = repo1.createSegment(
            surahNumber = 1,
            surahNameArabic = "الفاتحة",
            startAyah = 1,
            endAyah = 4,
            repetitionCount = 5
        )
        repo1.markSegmentMemorized(segId)

        val summaryAfterMem = repo1.getSummaryOnce()
        assertEquals(4, summaryAfterMem.memorizedAyahsCount)
        assertEquals(0, summaryAfterMem.dueForReviewAyahsCount) // Scheduled for +1 day

        // Advance clock by 2 days -> segment becomes due today
        now += TimeUnit.DAYS.toMillis(2)
        val summaryDue = repo1.getSummaryOnce()
        assertEquals(4, summaryDue.dueForReviewAyahsCount)
        assertEquals(1, summaryDue.dueForReviewSegmentsCount)

        // Submit correct review -> advances to level 1 (3 days)
        val reviewed = repo1.submitReviewAnswer(segId, isCorrect = true)
        assertEquals(1, reviewed?.srsLevel)
        db1.close()

        // Reopen database from disk to verify persistence after restart
        val db2 = Room.databaseBuilder(context, SihamDatabase::class.java, dbName)
            .addMigrations(SihamDatabase.MIGRATION_1_2, SihamDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()
        val repo2 = MemorizationRepository(
            memorizationDao = db2.memorizationDao(),
            ioDispatcher = Dispatchers.Unconfined,
            clock = { now }
        )
        val reloadedSegments = repo2.observeAllSegments().first()
        assertEquals(1, reloadedSegments.size)
        assertEquals(1, reloadedSegments.first().srsLevel)
        assertEquals(1, reloadedSegments.first().correctReviewsCount)
        assertEquals(5, reloadedSegments.first().repetitionCount)

        val logs = repo2.observeDailyLogs().first()
        assertTrue(logs.isNotEmpty())
        db2.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun `migration 2 to 3 creates memorization tables without losing existing data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_mig_2_3_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS surahs (
                        number INTEGER NOT NULL PRIMARY KEY,
                        nameArabic TEXT NOT NULL,
                        transliteration TEXT NOT NULL,
                        revelationType TEXT NOT NULL,
                        ayahCount INTEGER NOT NULL,
                        startGlobalIndex INTEGER NOT NULL,
                        startPage INTEGER NOT NULL,
                        startJuz INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO surahs VALUES (1, 'الفاتحة', 'Al-Fatihah', 'MECCAN', 7, 1, 1, 1)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.absolutePath)
                .callback(callback)
                .build()
        )
        val v2Db = helper.writableDatabase
        SihamDatabase.MIGRATION_2_3.migrate(v2Db)

        v2Db.query("SELECT nameArabic FROM surahs WHERE number = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("الفاتحة", cursor.getString(0))
        }
        v2Db.query("SELECT COUNT(*) FROM memorization_segments").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }
        v2Db.close()
        dbFile.delete()
    }

    @Test
    fun `daily reminder scheduler computes future delay and schedules or cancels WorkManager`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().build()
        )

        val now = ZonedDateTime.of(2026, 6, 1, 18, 0, 0, 0, ZoneId.of("UTC"))
        val sameDayDelay = MemorizationReminderScheduler.calculateInitialDelayMillis(20, 30, now)
        assertEquals(TimeUnit.MINUTES.toMillis(150), sameDayDelay)

        val nextDayDelay = MemorizationReminderScheduler.calculateInitialDelayMillis(9, 0, now)
        assertEquals(TimeUnit.HOURS.toMillis(15), nextDayDelay)

        MemorizationReminderScheduler.updateSchedule(context, enabled = true, hour = 20, minute = 0)
        val wm = WorkManager.getInstance(context)
        val activeWorks = wm.getWorkInfosForUniqueWork(MemorizationReminderScheduler.UNIQUE_WORK_NAME).get()
        assertTrue(activeWorks.isNotEmpty())
        assertNotEquals(WorkInfo.State.CANCELLED, activeWorks.first().state)

        MemorizationReminderScheduler.updateSchedule(context, enabled = false, hour = 20, minute = 0)
        val cancelledWorks = wm.getWorkInfosForUniqueWork(MemorizationReminderScheduler.UNIQUE_WORK_NAME).get()
        assertTrue(cancelledWorks.isEmpty() || cancelledWorks.first().state == WorkInfo.State.CANCELLED)
    }

    @Test
    fun `memorization reminder worker succeeds`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<MemorizationReminderWorker>(context).build()
        val result = worker.doWork()
        assertEquals(ListenableWorker.Result.success(), result)
    }
}
