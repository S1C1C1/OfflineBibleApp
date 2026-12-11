package com.offlinebible.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {
    @Query("SELECT * FROM translations ORDER BY name")
    fun observeTranslations(): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM translations ORDER BY name")
    suspend fun translations(): List<TranslationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(t: TranslationEntity)

    /** Ignores a repeated verse (a malformed download) instead of failing the whole install. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVerses(verses: List<VerseEntity>)

    @Insert
    suspend fun insertFootnotes(notes: List<FootnoteEntity>)

    @Query("DELETE FROM verses WHERE translationId = :id")
    suspend fun deleteVerses(id: String)

    @Query("DELETE FROM footnotes WHERE translationId = :id")
    suspend fun deleteFootnotes(id: String)

    @Query("DELETE FROM translations WHERE id = :id")
    suspend fun deleteTranslationRow(id: String)

    /** Removes verses left by an install that was interrupted before it finished. */
    @Query("DELETE FROM verses WHERE translationId NOT IN (SELECT id FROM translations)")
    suspend fun deleteOrphanVerses(): Int

    @Query("DELETE FROM footnotes WHERE translationId NOT IN (SELECT id FROM translations)")
    suspend fun deleteOrphanFootnotes(): Int

    @Query("SELECT * FROM verses WHERE translationId = :t AND bookId = :book AND chapter = :chapter ORDER BY verse")
    suspend fun chapter(t: String, book: String, chapter: Int): List<VerseEntity>

    @Query("SELECT * FROM footnotes WHERE translationId = :t AND bookId = :book AND chapter = :chapter ORDER BY verse, id")
    suspend fun footnotes(t: String, book: String, chapter: Int): List<FootnoteEntity>

    @Query("SELECT * FROM verses WHERE translationId = :t AND bookId = :book AND chapter = :chapter AND verse = :verse")
    suspend fun verse(t: String, book: String, chapter: Int, verse: Int): VerseEntity?

    @Query(
        """SELECT verses.* FROM verses JOIN verses_fts ON verses.rowId = verses_fts.rowid
           WHERE verses_fts MATCH :query AND verses.translationId = :t
             AND verses.bookOrder BETWEEN :fromOrder AND :toOrder
           ORDER BY verses.bookOrder, verses.chapter, verses.verse LIMIT :limit"""
    )
    suspend fun search(t: String, query: String, fromOrder: Int, toOrder: Int, limit: Int): List<VerseEntity>
}

@Dao
interface EsvCacheDao {
    @Query("SELECT * FROM esv_cache WHERE bookId = :book AND chapter = :chapter")
    suspend fun get(book: String, chapter: Int): EsvChapterEntity?

    @Query("SELECT bookId, chapter, verseCount, '' AS body, lastAccess FROM esv_cache")
    suspend fun index(): List<EsvChapterEntity>

    @Query("SELECT COALESCE(SUM(verseCount), 0) FROM esv_cache")
    fun observeVerseTotal(): Flow<Int>

    @Upsert
    suspend fun put(e: EsvChapterEntity)

    @Query("UPDATE esv_cache SET lastAccess = :now WHERE bookId = :book AND chapter = :chapter")
    suspend fun touch(book: String, chapter: Int, now: Long)

    @Query("DELETE FROM esv_cache WHERE bookId = :book AND chapter = :chapter")
    suspend fun delete(book: String, chapter: Int)

    @Query("DELETE FROM esv_cache")
    suspend fun clear()
}

@Dao
interface StudyDao {
    @Query("SELECT * FROM highlights WHERE bookId = :book AND chapter = :chapter")
    fun observeHighlights(book: String, chapter: Int): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM bookmarks WHERE bookId = :book AND chapter = :chapter")
    fun observeBookmarksIn(book: String, chapter: Int): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM notes WHERE bookId = :book AND chapter = :chapter")
    fun observeNotesIn(book: String, chapter: Int): Flow<List<NoteEntity>>

    @Query("SELECT * FROM highlights ORDER BY createdAt DESC")
    fun observeAllHighlights(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Upsert suspend fun upsertHighlights(h: List<HighlightEntity>)
    @Upsert suspend fun upsertBookmarks(b: List<BookmarkEntity>)
    @Upsert suspend fun upsertNote(n: NoteEntity)

    @Query("DELETE FROM highlights WHERE bookId = :book AND chapter = :chapter AND verse IN (:verses)")
    suspend fun deleteHighlights(book: String, chapter: Int, verses: List<Int>)

    @Query("DELETE FROM bookmarks WHERE bookId = :book AND chapter = :chapter AND verse IN (:verses)")
    suspend fun deleteBookmarks(book: String, chapter: Int, verses: List<Int>)

    @Query("DELETE FROM notes WHERE bookId = :book AND chapter = :chapter AND verse = :verse")
    suspend fun deleteNote(book: String, chapter: Int, verse: Int)
}
