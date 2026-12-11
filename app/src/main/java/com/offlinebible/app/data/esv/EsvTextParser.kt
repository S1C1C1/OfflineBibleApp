package com.offlinebible.app.data.esv

import com.offlinebible.app.data.Segment
import com.offlinebible.app.data.VerseBlock

/**
 * Splits the ESV API's plain-text output into verses. With the parameters [EsvClient] sends,
 * paragraphs are separated by blank lines, verse numbers appear as "[12]", poetry lines are
 * indented by 4 or more spaces, section headings are unindented lines with no verse number,
 * and the text ends with "(ESV)".
 */
object EsvTextParser {
    data class Result(val verses: List<VerseBlock>, val verseCount: Int)

    private val marker = Regex("""\[(\d+)]""")
    private val copyright = Regex("""\s*\(ESV\)\s*$""")

    fun parse(raw: String): Result {
        val text = raw.replace("\r", "").replace(copyright, "")
        val chunks = text.split(Regex("""\n[ \t]*\n""")).filter { it.isNotBlank() }
        val verses = LinkedHashMap<Int, MutableVerse>()
        var current: MutableVerse? = null
        val headings = mutableListOf<String>()

        for (chunk in chunks) {
            val lines = chunk.lines().filter { it.isNotBlank() }
            val isHeading = lines.size == 1 && !marker.containsMatchIn(chunk) &&
                !lines[0].startsWith(" ") && lines[0].trim().length < 120
            if (isHeading) { headings += lines[0].trim(); continue }

            var firstInChunk = true
            for (line in lines) {
                val indent = line.length - line.trimStart().length
                val poem = when { indent >= 8 -> 2; indent >= 4 -> 1; else -> 0 }
                val body = line.trim()
                var pos = 0
                var lineStart = true
                val matches = marker.findAll(body).toList()
                for (m in matches + listOf(null)) {
                    val end = m?.range?.first ?: body.length
                    val piece = body.substring(pos, end).trim()
                    if (piece.isNotEmpty()) {
                        val target = current ?: MutableVerse(0, null, true).also { verses[0] = it; current = it }
                        target.segments += Segment(piece, poem = poem, breakBefore = lineStart && (poem > 0 || firstInChunk) && target.segments.isNotEmpty())
                        lineStart = false
                        firstInChunk = false
                    }
                    if (m != null) {
                        val n = m.groupValues[1].toInt()
                        val v = verses.getOrPut(n) {
                            MutableVerse(n, headings.joinToString("\n").ifEmpty { null }, firstInChunk && poem == 0)
                        }
                        headings.clear()
                        current = v
                        pos = m.range.last + 1
                        if (lineStart && poem > 0) {
                            // The verse begins on this poetry line; mark its first segment to start a line.
                            v.startsOnPoetryLine = true
                        }
                        firstInChunk = false
                    }
                }
            }
        }
        val blocks = verses.values.filter { it.segments.isNotEmpty() }.map { v ->
            val segs = v.segments.mapIndexed { i, s -> if (i == 0 && v.startsOnPoetryLine) s.copy(breakBefore = true) else s }
            VerseBlock(v.number, segs, v.heading, v.paragraph)
        }
        return Result(blocks, blocks.count { it.number > 0 })
    }

    private class MutableVerse(val number: Int, val heading: String?, val paragraph: Boolean) {
        val segments = mutableListOf<Segment>()
        var startsOnPoetryLine = false
    }
}
