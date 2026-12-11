package com.offlinebible.app

import com.offlinebible.app.data.BibleRepository
import com.offlinebible.app.data.ChapterJsonParser
import com.offlinebible.app.data.Segment
import com.offlinebible.app.data.VerseCodec
import com.offlinebible.app.data.esv.EsvTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsingTest {
    @Test fun codecRoundTrips() {
        val segs = listOf(
            Segment("Blessed is the man", poem = 1, breakBefore = true),
            Segment("", noteMarker = true),
            Segment("I am the way", jesus = true),
        )
        assertEquals(segs, VerseCodec.decode(VerseCodec.encode(segs)))
    }

    @Test fun helloAoChapterBecomesVerses() {
        val chapter = mapOf(
            "number" to 1.0,
            "content" to listOf(
                mapOf("type" to "heading", "content" to listOf("The Creation")),
                mapOf("type" to "line_break"),
                mapOf("type" to "verse", "number" to 1.0, "content" to listOf("In the beginning God created the heavens and the earth.")),
                mapOf("type" to "verse", "number" to 2.0, "content" to listOf("Now the earth was formless", mapOf("noteId" to 0.0), "and void.")),
                mapOf("type" to "heading", "content" to listOf("The First Day")),
                mapOf("type" to "verse", "number" to 3.0, "content" to listOf(mapOf("text" to "Let there be light", "wordsOfJesus" to false))),
            ),
            "footnotes" to listOf(mapOf("noteId" to 0.0, "text" to "Cited in 2 Corinthians 4:6|2CO 4:6", "reference" to mapOf("chapter" to 1.0, "verse" to 2.0))),
        )
        val p = ChapterJsonParser.parse(chapter)
        assertEquals(3, p.verses.size)
        assertEquals("The Creation", p.verses[0].heading)
        assertTrue(p.verses[0].paragraph)
        assertNull(p.verses[1].heading)
        assertEquals("Now the earth was formless and void.", p.verses[1].plainText)
        assertEquals("The First Day", p.verses[2].heading)
        assertEquals("Cited in 2 Corinthians 4:6", p.footnotes.single().text)
    }

    @Test fun esvTextSplitsHeadingsVersesAndPoetry() {
        // Shape of the ESV API's text output with the parameters EsvClient sends (sample wording).
        val raw = "The First Heading\n\n" +
            "  [1] First verse text. [2] Second verse\n\n" +
            "  continues here. [3] Third.\n\n" +
            "A Song\n\n" +
            "    [4] Poem line one,\n        poem line two.\n\n (ESV)"
        val r = EsvTextParser.parse(raw)
        assertEquals(4, r.verseCount)
        assertEquals(listOf(1, 2, 3, 4), r.verses.map { it.number })
        assertEquals("The First Heading", r.verses[0].heading)
        assertEquals("Second verse continues here.", r.verses[1].plainText)
        assertEquals("A Song", r.verses[3].heading)
        assertEquals(2, r.verses[3].segments.size)
        assertEquals(2, r.verses[3].segments[1].poem)
        assertTrue(r.verses[3].segments[1].breakBefore)
    }

    @Test fun ftsQueryBuilding() {
        assertEquals("love one another*", BibleRepository.toFtsQuery("love one another"))
        assertEquals("\"in the beginning\"", BibleRepository.toFtsQuery("\"In the Beginning\""))
        assertEquals("god*", BibleRepository.toFtsQuery("God's"))
        assertEquals("mother womb*", BibleRepository.toFtsQuery("mother’s womb"))
        assertEquals("\"mother s womb\"", BibleRepository.toFtsQuery("\"mother's womb\""))
        assertEquals("faith or love*", BibleRepository.toFtsQuery("faith OR love"))
        assertNull(BibleRepository.toFtsQuery("  ?! "))
    }
}
