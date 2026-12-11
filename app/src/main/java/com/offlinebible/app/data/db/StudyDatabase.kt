package com.offlinebible.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The reader's own data: highlights, bookmarks and notes. Kept separate from the Bible texts so
 * it stays small enough for Android backup. Uses a rollback journal instead of WAL so the
 * whole database is a single file, which backs up consistently.
 */
@Database(
    entities = [HighlightEntity::class, BookmarkEntity::class, NoteEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun study(): StudyDao

    companion object {
        const val DB_NAME = "study.db"

        fun create(context: Context): StudyDatabase =
            Room.databaseBuilder(context, StudyDatabase::class.java, DB_NAME)
                .setJournalMode(JournalMode.TRUNCATE)
                .build()
    }
}
