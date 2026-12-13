package com.sihamalislam.quran.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sihamalislam.quran.core.database.dao.QuranDao
import com.sihamalislam.quran.core.database.entity.AudioDownloadEntity
import com.sihamalislam.quran.core.database.entity.AyahEntity
import com.sihamalislam.quran.core.database.entity.AyahHighlightEntity
import com.sihamalislam.quran.core.database.entity.AyahNoteEntity
import com.sihamalislam.quran.core.database.entity.BookmarkEntity
import com.sihamalislam.quran.core.database.entity.QuranIntegrityMetaEntity
import com.sihamalislam.quran.core.database.entity.SurahEntity

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        BookmarkEntity::class,
        AyahNoteEntity::class,
        AyahHighlightEntity::class,
        QuranIntegrityMetaEntity::class,
        AudioDownloadEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SihamDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        private const val DATABASE_NAME = "siham_al_islam.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ayahs ADD COLUMN normalizedText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE ayahs ADD COLUMN normalizedTextCompact TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_normalizedText ON ayahs(normalizedText)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ayahs_normalizedTextCompact ON ayahs(normalizedTextCompact)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS audio_downloads (
                        reciterId TEXT NOT NULL,
                        surahNumber INTEGER NOT NULL,
                        surahNameArabic TEXT NOT NULL,
                        totalAyahs INTEGER NOT NULL,
                        downloadedAyahs INTEGER NOT NULL,
                        totalBytes INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        updatedAtMillis INTEGER NOT NULL,
                        PRIMARY KEY(reciterId, surahNumber)
                    )
                    """.trimIndent()
                )
            }
        }

        fun build(context: Context): SihamDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                SihamDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
