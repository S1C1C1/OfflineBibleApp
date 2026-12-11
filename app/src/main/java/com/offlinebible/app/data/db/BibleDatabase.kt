package com.offlinebible.app.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TranslationEntity::class, VerseEntity::class, VerseFts::class, FootnoteEntity::class,
        EsvChapterEntity::class, HighlightEntity::class, BookmarkEntity::class, NoteEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class BibleDatabase : RoomDatabase() {
    abstract fun bible(): BibleDao
    abstract fun esvCache(): EsvCacheDao
    abstract fun study(): StudyDao

    companion object {
        fun create(context: Context): BibleDatabase =
            Room.databaseBuilder(context, BibleDatabase::class.java, DB_NAME).build()

        const val DB_NAME = "bible.db"
    }
}
