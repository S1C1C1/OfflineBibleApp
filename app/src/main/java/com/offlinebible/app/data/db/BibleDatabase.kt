package com.offlinebible.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Downloaded Bible texts, their search index and the ESV cache. Large, and left out of backups.
 *
 * Version history: 1 = v0.1.0; 2 = v0.2.0 (translation sizes); 3 = search index uses unicode61,
 * and highlights/bookmarks/notes moved to [StudyDatabase]. Their old tables are copied over and
 * dropped by [StudyDataMover] on first launch, so the migration leaves them in place.
 */
@Database(
    entities = [
        TranslationEntity::class, VerseEntity::class, VerseFts::class, FootnoteEntity::class,
        EsvChapterEntity::class,
    ],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class BibleDatabase : RoomDatabase() {
    abstract fun bible(): BibleDao
    abstract fun esvCache(): EsvCacheDao

    companion object {
        fun create(context: Context): BibleDatabase =
            Room.databaseBuilder(context, BibleDatabase::class.java, DB_NAME)
                .addMigrations(MIGRATION_2_3)
                .build()

        const val DB_NAME = "bible.db"

        /** Rebuilds the search index with the unicode61 tokenizer. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("BEFORE_UPDATE", "BEFORE_DELETE", "AFTER_UPDATE", "AFTER_INSERT").forEach {
                    db.execSQL("DROP TRIGGER IF EXISTS room_fts_content_sync_verses_fts_$it")
                }
                db.execSQL("DROP TABLE IF EXISTS `verses_fts`")
                db.execSQL(FTS_CREATE)
                FTS_TRIGGERS.forEach(db::execSQL)
                db.execSQL("INSERT INTO verses_fts(verses_fts) VALUES('rebuild')")
            }
        }

        // Must match what Room generates for VerseFts (see schemas/.../3.json and BibleDatabase_Impl).
        private const val FTS_CREATE =
            "CREATE VIRTUAL TABLE IF NOT EXISTS `verses_fts` USING FTS4(`text` TEXT NOT NULL, tokenize=unicode61, content=`verses`)"
        private val FTS_TRIGGERS = listOf(
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_verses_fts_BEFORE_UPDATE BEFORE UPDATE ON `verses` BEGIN DELETE FROM `verses_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_verses_fts_BEFORE_DELETE BEFORE DELETE ON `verses` BEGIN DELETE FROM `verses_fts` WHERE `docid`=OLD.`rowid`; END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_verses_fts_AFTER_UPDATE AFTER UPDATE ON `verses` BEGIN INSERT INTO `verses_fts`(`docid`, `text`) VALUES (NEW.`rowid`, NEW.`text`); END",
            "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_verses_fts_AFTER_INSERT AFTER INSERT ON `verses` BEGIN INSERT INTO `verses_fts`(`docid`, `text`) VALUES (NEW.`rowid`, NEW.`text`); END",
        )
    }
}
