package com.offlinebible.app.data

import android.util.JsonReader
import android.util.JsonToken
import androidx.room.withTransaction
import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.db.FootnoteEntity
import com.offlinebible.app.data.db.TranslationEntity
import com.offlinebible.app.data.db.VerseEntity
import com.offlinebible.app.data.remote.CatalogTranslation
import com.offlinebible.app.data.remote.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import kotlin.coroutines.coroutineContext

/**
 * Downloads a whole translation (one JSON file) and stores it verse by verse. The file is
 * read as a stream, a chapter at a time, so a 7–10 MB download never sits in memory at once.
 * The translations row is written last, so an interrupted install is never shown as installed.
 */
class TranslationInstaller(private val db: BibleDatabase, private val dbFile: java.io.File? = null) {

    /** Database size on disk after flushing the write-ahead log, or null if the file isn't known. */
    private fun databaseBytes(): Long? {
        val file = dbFile ?: return null
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        return listOf("", "-wal", "-shm").sumOf { java.io.File(file.path + it).length() }
    }

    suspend fun install(t: CatalogTranslation, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val dao = db.bible()
        dao.deleteTranslationRow(t.id)
        dao.deleteVerses(t.id)
        dao.deleteFootnotes(t.id)
        var stored = 0
        val before = databaseBytes()
        val (stream, downloadBytes) = Http.open(t.completeUrl)
        stream.use { input ->
            JsonReader(InputStreamReader(input, Charsets.UTF_8)).use { r ->
                r.beginObject()
                while (r.hasNext()) {
                    if (r.nextName() != "books") { r.skipValue(); continue }
                    r.beginArray()
                    var booksDone = 0
                    while (r.hasNext()) {
                        coroutineContext.ensureActive()
                        val (verses, notes) = readBook(r, t.id)
                        db.withTransaction {
                            if (verses.isNotEmpty()) dao.insertVerses(verses)
                            if (notes.isNotEmpty()) dao.insertFootnotes(notes)
                        }
                        stored += verses.size
                        booksDone++
                        onProgress((booksDone / t.numberOfBooks.coerceAtLeast(1).toFloat()).coerceAtMost(1f))
                    }
                    r.endArray()
                }
                r.endObject()
            }
        }
        if (stored == 0) error("The download contained no verses")
        val after = databaseBytes()
        // Measured growth of the database. If that looks wrong (the file reused free pages, or
        // another download grew the file at the same time), use the usual ratio instead.
        val measured = if (before != null && after != null) after - before else 0L
        val storageBytes = when {
            downloadBytes > 0 && (measured < downloadBytes / 2 || measured > downloadBytes * 4) ->
                StorageEstimate.fromDownload(downloadBytes)
            measured > 0 -> measured
            else -> StorageEstimate.fromVerses(stored)
        }
        dao.insertTranslation(
            TranslationEntity(
                id = t.id, name = t.englishName.ifBlank { t.name }, shortName = t.shortName,
                languageName = t.languageName, licenseUrl = t.licenseUrl,
                licenseSummary = t.licenseSummary, verseCount = stored, installedAt = System.currentTimeMillis(),
                storageBytes = storageBytes,
            )
        )
    }

    private fun readBook(r: JsonReader, translationId: String): Pair<List<VerseEntity>, List<FootnoteEntity>> {
        var bookId: String? = null
        val chapters = mutableListOf<Map<*, *>>()
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "id" -> bookId = r.nextString()
                "chapters" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        val c = readValue(r) as? Map<*, *>
                        (c?.get("chapter") as? Map<*, *>)?.let { chapters += it }
                    }
                    r.endArray()
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        val book = bookId?.let { Canon.bookOrNull(it) } ?: return emptyList<VerseEntity>() to emptyList()
        val verses = mutableListOf<VerseEntity>()
        val notes = mutableListOf<FootnoteEntity>()
        for (c in chapters) {
            val parsed = ChapterJsonParser.parse(c)
            parsed.verses.forEach { v ->
                verses += VerseEntity(
                    translationId = translationId, bookId = book.id, bookOrder = book.order,
                    chapter = parsed.number, verse = v.number, text = v.plainText,
                    content = VerseCodec.encode(v.segments), heading = v.heading, paragraph = v.paragraph,
                )
            }
            parsed.footnotes.forEach { f ->
                notes += FootnoteEntity(
                    translationId = translationId, bookId = book.id,
                    chapter = parsed.number, verse = f.verse, text = f.text,
                )
            }
        }
        return verses to notes
    }

    /** Reads any JSON value into Map / List / String / Double / Boolean / null. */
    private fun readValue(r: JsonReader): Any? = when (r.peek()) {
        JsonToken.BEGIN_OBJECT -> {
            val m = LinkedHashMap<String, Any?>()
            r.beginObject()
            while (r.hasNext()) m[r.nextName()] = readValue(r)
            r.endObject()
            m
        }
        JsonToken.BEGIN_ARRAY -> {
            val l = ArrayList<Any?>()
            r.beginArray()
            while (r.hasNext()) l += readValue(r)
            r.endArray()
            l
        }
        JsonToken.STRING -> r.nextString()
        JsonToken.NUMBER -> r.nextDouble()
        JsonToken.BOOLEAN -> r.nextBoolean()
        JsonToken.NULL -> { r.nextNull(); null }
        else -> { r.skipValue(); null }
    }
}

/**
 * Rough space a translation takes in the app's database. Measured on full installs:
 * BSB 7.6 MB download -> 14.0 MB stored, KJV 7.0 MB -> 14.5 MB (about 460 bytes a verse),
 * the stored text plus its search index.
 */
object StorageEstimate {
    fun fromDownload(downloadBytes: Long): Long = downloadBytes * 2
    fun fromVerses(verses: Int): Long = verses * 460L
}

/** Turns one chapter of bible.helloao.org JSON (already read into maps and lists) into verses. */
object ChapterJsonParser {
    data class Parsed(val number: Int, val verses: List<VerseBlock>, val footnotes: List<Footnote>)

    private val usfmRef = Regex("""\|[1-3]?[A-Z]{2,3} [0-9:\-–,]+""")

    fun parse(chapter: Map<*, *>): Parsed {
        val number = (chapter["number"] as? Number)?.toInt() ?: 1
        val verses = LinkedHashMap<Int, VerseBlock>()
        val headings = mutableListOf<String>()
        var paragraph = true
        for (item in chapter["content"] as? List<*> ?: emptyList<Any>()) {
            val m = item as? Map<*, *> ?: continue
            when (m["type"]) {
                "heading", "hebrew_subtitle" -> textOf(m["content"]).takeIf { it.isNotBlank() }?.let { headings += it }
                "line_break" -> paragraph = true
                "verse" -> {
                    val n = (m["number"] as? Number)?.toInt() ?: continue
                    val segs = segmentsOf(m["content"] as? List<*> ?: emptyList<Any>())
                    val existing = verses[n]
                    verses[n] = if (existing == null) {
                        VerseBlock(n, segs, headings.joinToString("\n").ifEmpty { null }, paragraph)
                    } else {
                        // A verse split by a heading or paragraph break: continue it on a new line.
                        existing.copy(segments = existing.segments + segs.mapIndexed { i, s -> if (i == 0) s.copy(breakBefore = true) else s })
                    }
                    headings.clear()
                    paragraph = false
                }
            }
        }
        val notes = (chapter["footnotes"] as? List<*>).orEmpty().mapNotNull { f ->
            val fm = f as? Map<*, *> ?: return@mapNotNull null
            val ref = fm["reference"] as? Map<*, *>
            val verse = (ref?.get("verse") as? Number)?.toInt() ?: return@mapNotNull null
            val text = (fm["text"] as? String)?.replace(usfmRef, "")?.trim().orEmpty()
            if (text.isEmpty()) null else Footnote(verse, text)
        }
        return Parsed(number, verses.values.toList(), notes)
    }

    private fun textOf(v: Any?): String = when (v) {
        is String -> v
        is List<*> -> v.joinToString(" ") { textOf(it) }.trim()
        is Map<*, *> -> (v["text"] as? String) ?: (v["heading"] as? String).orEmpty()
        else -> ""
    }

    private fun segmentsOf(content: List<*>): List<Segment> {
        val out = mutableListOf<Segment>()
        var pendingBreak = false
        for (c in content) {
            when (c) {
                is String -> { out += Segment(c, breakBefore = pendingBreak); pendingBreak = false }
                is Map<*, *> -> when {
                    c["lineBreak"] == true -> pendingBreak = true
                    c.containsKey("noteId") -> out += Segment("", noteMarker = true)
                    c["text"] is String -> {
                        val poem = (c["poem"] as? Number)?.toInt() ?: 0
                        out += Segment(
                            text = c["text"] as String,
                            poem = poem,
                            jesus = c["wordsOfJesus"] == true,
                            breakBefore = pendingBreak || poem > 0,
                        )
                        pendingBreak = false
                    }
                    else -> Unit // inline headings and other markers are not part of the verse text
                }
            }
        }
        return out
    }
}
