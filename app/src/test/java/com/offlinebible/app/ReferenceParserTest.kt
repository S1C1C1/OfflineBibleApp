package com.offlinebible.app

import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ChapterRef
import com.offlinebible.app.data.ReferenceParser
import com.offlinebible.app.data.VerseRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReferenceParserTest {
    @Test fun fullReference() = assertEquals(VerseRef("JHN", 3, 16), ReferenceParser.parse("John 3:16"))
    @Test fun abbreviationsAndSpaces() = assertEquals(VerseRef("JHN", 3, 16), ReferenceParser.parse("jn 3 16"))
    @Test fun numberedBook() = assertEquals(VerseRef("1CO", 13), ReferenceParser.parse("1 cor 13"))
    @Test fun romanNumeralBook() = assertEquals(VerseRef("2TI", 3, 16), ReferenceParser.parse("II Timothy 3:16"))
    @Test fun psalmSingular() = assertEquals(VerseRef("PSA", 23), ReferenceParser.parse("Psalm 23"))
    @Test fun bookOnly() = assertEquals(VerseRef("REV", 1), ReferenceParser.parse("Rev"))
    @Test fun multiWordBook() = assertEquals(VerseRef("SNG", 2, 4), ReferenceParser.parse("Song of Songs 2:4"))
    @Test fun oneChapterBookTreatsNumberAsVerse() = assertEquals(VerseRef("JUD", 1, 5), ReferenceParser.parse("Jude 5"))
    @Test fun clampsChapter() = assertEquals(VerseRef("GEN", 50), ReferenceParser.parse("Gen 99"))
    @Test fun prefixOfName() = assertEquals(VerseRef("PHP", 4, 13), ReferenceParser.parse("Philip 4:13"))
    @Test fun nonsense() = assertNull(ReferenceParser.parse("hello world 3"))

    @Test fun canonHas66BooksAnd1189Chapters() {
        assertEquals(66, Canon.books.size)
        assertEquals(1189, Canon.totalChapters)
    }

    @Test fun globalIndexRoundTrips() {
        for (i in 0 until Canon.totalChapters) assertEquals(i, Canon.globalIndex(Canon.chapterAt(i)))
        assertEquals(ChapterRef("REV", 22), Canon.chapterAt(Canon.totalChapters - 1))
    }
}
