package com.offlinebible.app.data

import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.db.EsvChapterEntity
import com.offlinebible.app.data.db.TranslationEntity
import com.offlinebible.app.data.esv.EsvCachePolicy
import com.offlinebible.app.data.esv.EsvClient
import com.offlinebible.app.data.esv.EsvTextParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

const val ESV_ID = "ESV"
const val ESV_ATTRIBUTION =
    "Scripture quotations are from the ESV® Bible (The Holy Bible, English Standard Version®), " +
        "© 2001 by Crossway, a publishing ministry of Good News Publishers. Used by permission. " +
        "All rights reserved. www.esv.org"

/** A translation the reader can show: an installed one, or the ESV (online with a small cache). */
data class ReadableTranslation(val id: String, val shortName: String, val name: String, val isEsv: Boolean = false)

sealed interface ChapterResult {
    data class Loaded(val content: ChapterContent, val fromCache: Boolean = false) : ChapterResult
    data class Failed(val message: String, val needsSetup: Boolean = false) : ChapterResult
}

data class SearchHit(val bookId: String, val chapter: Int, val verse: Int, val text: String)

class BibleRepository(
    private val db: BibleDatabase,
    private val settings: SettingsStore,
    private val esv: EsvClient,
) {
    private val esvLock = Mutex()
    /** ESV chapters the storage rule won't let us keep (e.g. one-chapter books) live only in memory. */
    private val esvMemory = object : LinkedHashMap<String, String>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > 4
    }

    val installed: Flow<List<TranslationEntity>> = db.bible().observeTranslations()

    val readable: Flow<List<ReadableTranslation>> = installed.map { list ->
        list.map { ReadableTranslation(it.id, it.shortName, it.name) } +
            ReadableTranslation(ESV_ID, "ESV", "English Standard Version", isEsv = true)
    }

    val esvCachedVerses: Flow<Int> = db.esvCache().observeVerseTotal()

    suspend fun loadChapter(translationId: String, bookId: String, chapter: Int): ChapterResult {
        if (translationId == ESV_ID) return loadEsv(bookId, chapter)
        val rows = db.bible().chapter(translationId, bookId, chapter)
        if (rows.isEmpty()) {
            return ChapterResult.Failed(
                if (translationId.isBlank()) "Download a translation to start reading."
                else "This chapter isn't in the downloaded $translationId text.",
                needsSetup = translationId.isBlank(),
            )
        }
        val notes = db.bible().footnotes(translationId, bookId, chapter).map { Footnote(it.verse, it.text) }
        val verses = rows.map { VerseBlock(it.verse, VerseCodec.decode(it.content), it.heading, it.paragraph) }
        return ChapterResult.Loaded(ChapterContent(translationId, bookId, chapter, verses, notes))
    }

    private suspend fun loadEsv(bookId: String, chapter: Int): ChapterResult = esvLock.withLock {
        val dao = db.esvCache()
        val now = System.currentTimeMillis()
        val key = "$bookId.$chapter"
        dao.get(bookId, chapter)?.let { cached ->
            dao.touch(bookId, chapter, now)
            return ChapterResult.Loaded(esvContent(bookId, chapter, cached.body), fromCache = true)
        }
        esvMemory[key]?.let { return ChapterResult.Loaded(esvContent(bookId, chapter, it)) }

        val apiKey = settings.current.esvApiKey
        if (apiKey.isBlank()) {
            return ChapterResult.Failed("Add your free ESV API key in Translations to read the ESV.", needsSetup = true)
        }
        val body = try {
            esv.passageText(apiKey, "${Canon.book(bookId).name} $chapter")
        } catch (e: Exception) {
            return ChapterResult.Failed(e.message ?: "Couldn't reach the ESV API. Check your connection.")
        }
        val parsed = EsvTextParser.parse(body)
        val plan = EsvCachePolicy.plan(
            existing = dao.index().map { EsvCachePolicy.Entry(it.bookId, it.chapter, it.verseCount, it.lastAccess) },
            incoming = EsvCachePolicy.Entry(bookId, chapter, parsed.verseCount, now),
            bookTotal = { Canon.book(it).totalVerses },
        )
        if (plan.store) {
            plan.evict.forEach { dao.delete(it.bookId, it.chapter) }
            dao.put(EsvChapterEntity(bookId, chapter, parsed.verseCount, body, now))
        } else {
            esvMemory[key] = body
        }
        ChapterResult.Loaded(ChapterContent(ESV_ID, bookId, chapter, parsed.verses, attribution = ESV_ATTRIBUTION))
    }

    private fun esvContent(bookId: String, chapter: Int, body: String) =
        ChapterContent(ESV_ID, bookId, chapter, EsvTextParser.parse(body).verses, attribution = ESV_ATTRIBUTION)

    suspend fun clearEsvCache() = esvLock.withLock { db.esvCache().clear(); esvMemory.clear() }

    /** Text of one verse in a translation, for the compare view. ESV verses are fetched, never stored. */
    suspend fun verseText(translationId: String, ref: VerseRef): String? {
        val verse = ref.verse ?: return null
        if (translationId == ESV_ID) {
            db.esvCache().get(ref.bookId, ref.chapter)?.let { cached ->
                return EsvTextParser.parse(cached.body).verses.firstOrNull { it.number == verse }?.plainText
            }
            val key = settings.current.esvApiKey
            if (key.isBlank()) return null
            return runCatching { esv.passageText(key, ref.display(), forCompare = true).trim().removeSuffix("(ESV)").trim() }.getOrNull()
        }
        return db.bible().verse(translationId, ref.bookId, ref.chapter, verse)?.text
    }

    suspend fun search(translationId: String, query: String, scope: SearchScope): List<SearchHit> {
        val fts = toFtsQuery(query) ?: return emptyList()
        val (from, to) = when (scope) { SearchScope.All -> 1 to 66; SearchScope.OldTestament -> 1 to 39; SearchScope.NewTestament -> 40 to 66 }
        return db.bible().search(translationId, fts, from, to, 500).map { SearchHit(it.bookId, it.chapter, it.verse, it.text) }
    }

    /** Deletes a translation and compacts the database, so its space is really given back. */
    suspend fun deleteTranslation(id: String) {
        db.bible().deleteTranslationRow(id)
        db.bible().deleteVerses(id)
        db.bible().deleteFootnotes(id)
        compact()
    }

    /**
     * SQLite keeps deleted rows' space inside the file until it is vacuumed. Failing to compact
     * only means the space is freed later, so errors are logged rather than shown.
     */
    suspend fun compact() = withContext(Dispatchers.IO) {
        runCatching { db.openHelper.writableDatabase.execSQL("VACUUM") }
            .onFailure { android.util.Log.w("OfflineBible", "VACUUM failed", it) }
        Unit
    }

    suspend fun cleanUpInterruptedInstalls() {
        val removed = db.bible().deleteOrphanVerses() + db.bible().deleteOrphanFootnotes()
        if (removed > 0) compact()
    }

    companion object {
        private val apostrophes = Regex("['’‘ʼ]")

        /**
         * Turns typed text into a full-text query. "love one another" → every word, the last as
         * a prefix. "God's" → "god", since the index splits "God’s" into "god" and "s". A quoted
         * phrase stays a phrase. Words are lowercased so AND, OR, NOT and NEAR are never read
         * as search operators.
         */
        fun toFtsQuery(input: String): String? {
            val trimmed = input.trim().lowercase()
            if (trimmed.length >= 2 && trimmed.startsWith('"') && trimmed.endsWith('"')) {
                val phrase = trimmed.trim('"').split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
                return if (phrase.isEmpty()) null else phrase.joinToString(" ", "\"", "\"")
            }
            val words = trimmed.split(Regex("\\s+"))
                .map { it.split(apostrophes).first() } // "god's" → "god"
                .flatMap { it.split(Regex("[^\\p{L}\\p{N}]+")) }
                .filter { it.isNotEmpty() }
            if (words.isEmpty()) return null
            return words.mapIndexed { i, w -> if (i == words.lastIndex) "$w*" else w }.joinToString(" ")
        }
    }
}

enum class SearchScope { All, OldTestament, NewTestament }
