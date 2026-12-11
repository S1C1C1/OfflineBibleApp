package com.offlinebible.app.data.db

import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Before v0.3.0, highlights, bookmarks and notes were stored in the Bible database. This copies
 * any that are still there into [StudyDatabase] and then drops the old tables. Safe to run on
 * every launch: it does nothing once the old tables are gone.
 */
class StudyDataMover(private val bible: BibleDatabase, private val study: StudyDatabase) {

    suspend fun run() = withContext(Dispatchers.IO) {
        val old = bible.openHelper.writableDatabase
        val tables = old.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('highlights','bookmarks','notes')").use { c ->
            buildSet { while (c.moveToNext()) add(c.getString(0)) }
        }
        if (tables.isEmpty()) return@withContext

        val highlights = if ("highlights" in tables) old.query("SELECT bookId, chapter, verse, color, createdAt FROM highlights").use { c ->
            buildList { while (c.moveToNext()) add(HighlightEntity(c.getString(0), c.getInt(1), c.getInt(2), c.getInt(3), c.getLong(4))) }
        } else emptyList()
        val bookmarks = if ("bookmarks" in tables) old.query("SELECT bookId, chapter, verse, createdAt FROM bookmarks").use { c ->
            buildList { while (c.moveToNext()) add(BookmarkEntity(c.getString(0), c.getInt(1), c.getInt(2), c.getLong(3))) }
        } else emptyList()
        val notes = if ("notes" in tables) old.query("SELECT bookId, chapter, verse, text, updatedAt FROM notes").use { c ->
            buildList { while (c.moveToNext()) add(NoteEntity(c.getString(0), c.getInt(1), c.getInt(2), c.getString(3), c.getLong(4))) }
        } else emptyList()

        // Copy first, drop after: if the app stops in between, the next launch copies again
        // (upserts, so nothing is duplicated) and then drops.
        val dao = study.study()
        study.withTransaction {
            if (highlights.isNotEmpty()) dao.upsertHighlights(highlights)
            if (bookmarks.isNotEmpty()) dao.upsertBookmarks(bookmarks)
            notes.forEach { dao.upsertNote(it) }
        }
        tables.forEach { old.execSQL("DROP TABLE IF EXISTS `$it`") }
    }
}
