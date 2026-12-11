package com.offlinebible.app.data

/** A run of verse text. [poem] is the poetry indent level (0 = prose). */
data class Segment(
    val text: String,
    val poem: Int = 0,
    val jesus: Boolean = false,
    val breakBefore: Boolean = false,
    val noteMarker: Boolean = false,
)

data class VerseBlock(
    val number: Int,
    val segments: List<Segment>,
    val heading: String?,
    val paragraph: Boolean,
) {
    val plainText: String
        get() = segments.filterNot { it.noteMarker }.joinToString(" ") { it.text.trim() }
            .replace(Regex("\\s+"), " ").trim()
}

data class Footnote(val verse: Int, val text: String)

data class ChapterContent(
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val verses: List<VerseBlock>,
    val footnotes: List<Footnote> = emptyList(),
    /** Copyright line that must be shown with the text (ESV). */
    val attribution: String? = null,
)

/** Encodes a verse's segments in one string column: segments split by RS, flags and text by US. */
object VerseCodec {
    private const val SEG = '\u001E'
    private const val FIELD = '\u001F'

    fun encode(segments: List<Segment>): String = segments.joinToString(SEG.toString()) { s ->
        buildString {
            if (s.poem > 0) append(s.poem.coerceAtMost(9))
            if (s.jesus) append('J')
            if (s.breakBefore) append('B')
            if (s.noteMarker) append('N')
            append(FIELD)
            append(s.text)
        }
    }

    fun decode(content: String): List<Segment> {
        if (content.isEmpty()) return emptyList()
        return content.split(SEG).map { raw ->
            val idx = raw.indexOf(FIELD)
            val flags = if (idx >= 0) raw.substring(0, idx) else ""
            val text = if (idx >= 0) raw.substring(idx + 1) else raw
            Segment(
                text = text,
                poem = flags.firstOrNull { it.isDigit() }?.digitToInt() ?: 0,
                jesus = 'J' in flags,
                breakBefore = 'B' in flags,
                noteMarker = 'N' in flags,
            )
        }
    }
}
