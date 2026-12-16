package com.sihamalislam.quran

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.sihamalislam.quran.core.database.SihamDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SihamDatabaseMigrationTest {

    @Test
    fun `migrating database from v1 to v3 preserves user bookmarks, notes, highlights, and audio downloads`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v1_v3.db"
        context.deleteDatabase(dbName)

        // 1. Create authentic v1 SQLite database matching original SihamDatabase v1 schema
        val v1Helper = object : SQLiteOpenHelper(context, dbName, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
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
                    """
                    CREATE TABLE IF NOT EXISTS ayahs (
                        globalIndex INTEGER NOT NULL PRIMARY KEY,
                        surahNumber INTEGER NOT NULL,
                        ayahNumber INTEGER NOT NULL,
                        textUthmani TEXT NOT NULL,
                        juz INTEGER NOT NULL,
                        hizb INTEGER NOT NULL,
                        rubInHizb INTEGER NOT NULL,
                        page INTEGER NOT NULL,
                        isSajdah INTEGER NOT NULL,
                        sajdahType TEXT,
                        pauseMarks TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_ayahs_surahNumber_ayahNumber ON ayahs(surahNumber, ayahNumber)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_juz ON ayahs(juz)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_page ON ayahs(page)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_hizb ON ayahs(hizb)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        surahNumber INTEGER NOT NULL,
                        ayahNumber INTEGER NOT NULL,
                        surahNameArabic TEXT NOT NULL,
                        label TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_bookmarks_surahNumber_ayahNumber ON bookmarks(surahNumber, ayahNumber)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_notes (
                        surahNumber INTEGER NOT NULL,
                        ayahNumber INTEGER NOT NULL,
                        noteText TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(surahNumber, ayahNumber)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS ayah_highlights (
                        surahNumber INTEGER NOT NULL,
                        ayahNumber INTEGER NOT NULL,
                        colorName TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(surahNumber, ayahNumber)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS quran_integrity_meta (
                        id INTEGER NOT NULL PRIMARY KEY,
                        databaseVersion INTEGER NOT NULL,
                        sourceName TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        retrievedAtUtc TEXT NOT NULL,
                        verifiedAtUtc TEXT NOT NULL,
                        sha256Uthmani TEXT NOT NULL,
                        sha256Metadata TEXT NOT NULL,
                        surahCount INTEGER NOT NULL,
                        ayahCount INTEGER NOT NULL,
                        numberingSystem TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        v1Helper.writableDatabase.use { db ->
            db.execSQL(
                "INSERT INTO surahs VALUES (1, 'الفاتحة', 'Al-Faatiha', 'MECCAN', 7, 1, 1, 1)"
            )
            db.execSQL(
                "INSERT INTO ayahs VALUES (1, 1, 1, 'بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ', 1, 1, 1, 1, 0, NULL, '')"
            )
            db.execSQL(
                "INSERT INTO bookmarks(surahNumber, ayahNumber, surahNameArabic, label, createdAtMillis) VALUES (1, 1, 'الفاتحة', 'سورة الفاتحة - آية 1', 1000)"
            )
            db.execSQL(
                "INSERT INTO ayah_notes VALUES (1, 1, 'ملاحظة مهمة', 1001)"
            )
            db.execSQL(
                "INSERT INTO ayah_highlights VALUES (1, 1, 'GOLD', 1002)"
            )
        }
        v1Helper.close()

        // 2. Execute MIGRATION_1_2 manually and insert a v2 audio_downloads row
        val supportHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                    override fun onCreate(db: SupportSQLiteDatabase) = Unit
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {
                        if (oldVersion < 2) {
                            SihamDatabase.MIGRATION_1_2.migrate(db)
                        }
                    }
                })
                .build()
        )
        supportHelper.writableDatabase.use { db ->
            db.execSQL(
                """
                INSERT INTO audio_downloads VALUES ('Alafasy_128kbps', 1, 'الفاتحة', 7, 7, 250000, 'COMPLETED', 2000)
                """.trimIndent()
            )
        }
        supportHelper.close()

        // 3. Open Room database at version 3 running MIGRATION_2_3 (and full Room schema verification)
        val roomDb = Room.databaseBuilder(context, SihamDatabase::class.java, dbName)
            .addMigrations(SihamDatabase.MIGRATION_1_2, SihamDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val bookmarks = roomDb.quranDao().observeAllBookmarks().first()
            assertEquals(1, bookmarks.size)
            assertEquals(1, bookmarks[0].surahNumber)
            assertEquals(1, bookmarks[0].ayahNumber)

            val notes = roomDb.quranDao().observeAllNotes().first()
            assertEquals(1, notes.size)
            assertEquals("ملاحظة مهمة", notes[0].noteText)

            val highlights = roomDb.quranDao().observeHighlightsForSurah(1).first()
            assertEquals("GOLD", highlights.firstOrNull()?.colorName)

            val download = roomDb.quranDao().getAudioDownload("Alafasy_128kbps", 1)
            assertNotNull(download)
            assertEquals("COMPLETED", download?.status)
            assertEquals(7, download?.downloadedAyahs)

            // Verify newly migrated memorization tables exist and are queryable
            val segments = roomDb.memorizationDao().observeAllSegments().first()
            assertTrue(segments.isEmpty())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
