package com.offlinebible.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TranslationEntity::class, VerseEntity::class, VerseFts::class, FootnoteEntity::class,
        EsvChapterEntity::class, HighlightEntity::class, BookmarkEntity::class, NoteEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class BibleDatabase : RoomDatabase() {
    abstract fun bible(): BibleDao
    abstract fun esvCache(): EsvCacheDao
    abstract fun study(): StudyDao

    companion object {
        fun create(context: Context): BibleDatabase =
            Room.databaseBuilder(context, BibleDatabase::class.java, "bible.db").build()
    }
}
