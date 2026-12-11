package com.offlinebible.app.data

data class VerseRef(val bookId: String, val chapter: Int, val verse: Int? = null) {
    val book: Book get() = Canon.book(bookId)
    fun display(): String = buildString {
        append(book.name); append(' '); append(chapter)
        if (verse != null) { append(':'); append(verse) }
    }
}

/**
 * Parses what people type into a "go to" box: "John 3:16", "jn 3 16", "1 cor 13",
 * "Ps 23", "Jude 5" (single-chapter books treat a lone number as the verse), "Rev".
 */
object ReferenceParser {
    private val pattern = Regex("""^\s*([1-3]?\s*[A-Za-z][A-Za-z .]*?)\s*(\d+)?(?:\s*[:. ]\s*(\d+))?\s*$""")

    fun parse(input: String): VerseRef? {
        val m = pattern.matchEntire(input.trim()) ?: return null
        val book = Canon.findBook(m.groupValues[1]) ?: return null
        val first = m.groupValues[2].toIntOrNull()
        val second = m.groupValues[3].toIntOrNull()
        if (first == null) return VerseRef(book.id, 1)
        if (book.chapterCount == 1 && second == null) {
            return VerseRef(book.id, 1, first.coerceIn(1, book.versesIn(1)))
        }
        val chapter = first.coerceIn(1, book.chapterCount)
        val verse = second?.coerceIn(1, book.versesIn(chapter))
        return VerseRef(book.id, chapter, verse)
    }
}
