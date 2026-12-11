package com.offlinebible.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/** A Bible translation stored fully on the device. */
@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortName: String,
    val languageName: String,
    val licenseUrl: String?,
    val licenseSummary: String,
    val verseCount: Int,
    val installedAt: Long,
    /** Space the translation takes on the device, measured when it was installed (0 if unknown). */
    @ColumnInfo(defaultValue = "0") val storageBytes: Long = 0,
)

/**
 * One verse. [content] keeps formatting (poetry lines, words of Jesus, line breaks) in a
 * compact encoding read by [com.offlinebible.app.data.VerseCodec]; [text] is plain text for search.
 */
@Entity(
    tableName = "verses",
    indices = [Index(value = ["translationId", "bookId", "chapter", "verse"], unique = true)],
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val translationId: String,
    val bookId: String,
    val bookOrder: Int,
    val chapter: Int,
    val verse: Int,
    val text: String,
    val content: String,
    /** Section heading(s) shown before this verse, joined with newlines. */
    val heading: String?,
    /** True when this verse starts a new paragraph. */
    val paragraph: Boolean,
)

@Fts4(contentEntity = VerseEntity::class)
@Entity(tableName = "verses_fts")
data class VerseFts(val text: String)

@Entity(tableName = "footnotes", indices = [Index(value = ["translationId", "bookId", "chapter"])])
data class FootnoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
)

/**
 * ESV chapters kept for offline reading. Crossway's API terms cap what may be stored
 * (500 verses, and never more than half of a book), so [com.offlinebible.app.data.esv.EsvCachePolicy]
 * evicts the least recently read chapters to stay within it.
 */
@Entity(tableName = "esv_cache", primaryKeys = ["bookId", "chapter"])
data class EsvChapterEntity(
    val bookId: String,
    val chapter: Int,
    val verseCount: Int,
    val body: String,
    val lastAccess: Long,
)

/** Highlights, bookmarks and notes are keyed by reference, so they follow you across translations. */
@Entity(tableName = "highlights", primaryKeys = ["bookId", "chapter", "verse"])
data class HighlightEntity(
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val color: Int,
    val createdAt: Long,
)

@Entity(tableName = "bookmarks", primaryKeys = ["bookId", "chapter", "verse"])
data class BookmarkEntity(
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val createdAt: Long,
)

@Entity(tableName = "notes", primaryKeys = ["bookId", "chapter", "verse"])
data class NoteEntity(
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
    val updatedAt: Long,
)
