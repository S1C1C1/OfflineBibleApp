package com.offlinebible.app.data

import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.db.BookmarkEntity
import com.offlinebible.app.data.db.HighlightEntity
import com.offlinebible.app.data.db.NoteEntity

/** Highlights, bookmarks and notes. */
class StudyRepository(db: BibleDatabase) {
    private val dao = db.study()

    fun highlights(book: String, chapter: Int) = dao.observeHighlights(book, chapter)
    fun bookmarks(book: String, chapter: Int) = dao.observeBookmarksIn(book, chapter)
    fun notes(book: String, chapter: Int) = dao.observeNotesIn(book, chapter)
    val allHighlights = dao.observeAllHighlights()
    val allBookmarks = dao.observeAllBookmarks()
    val allNotes = dao.observeAllNotes()

    suspend fun setHighlight(book: String, chapter: Int, verses: List<Int>, color: Int?) {
        if (color == null) dao.deleteHighlights(book, chapter, verses)
        else dao.upsertHighlights(verses.map { HighlightEntity(book, chapter, it, color, System.currentTimeMillis()) })
    }

    suspend fun setBookmarked(book: String, chapter: Int, verses: List<Int>, on: Boolean) {
        if (on) dao.upsertBookmarks(verses.map { BookmarkEntity(book, chapter, it, System.currentTimeMillis()) })
        else dao.deleteBookmarks(book, chapter, verses)
    }

    suspend fun saveNote(book: String, chapter: Int, verse: Int, text: String) {
        if (text.isBlank()) dao.deleteNote(book, chapter, verse)
        else dao.upsertNote(NoteEntity(book, chapter, verse, text.trim(), System.currentTimeMillis()))
    }
}
