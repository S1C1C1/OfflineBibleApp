package com.offlinebible.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.offlinebible.app.data.BibleRepository
import com.offlinebible.app.data.ChapterResult
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.SearchScope
import com.offlinebible.app.data.SettingsStore
import com.offlinebible.app.data.TranslationInstaller
import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.esv.EsvClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Downloads a translation from a local server into a real Room database, then reads and searches it. */
@RunWith(RobolectricTestRunner::class)
class InstallAndReadTest {
    private lateinit var db: BibleDatabase
    private lateinit var repo: BibleRepository
    private val server = TestServer()

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, BibleDatabase::class.java).allowMainThreadQueries().build()
        repo = BibleRepository(db, SettingsStore(context), EsvClient())
    }

    @After fun tearDown() { db.close(); server.close() }

    @Test fun installReadAndSearch() = runBlocking {
        val progress = mutableListOf<Float>()
        TranslationInstaller(db).install(server.translation) { progress += it }
        assertEquals(1f, progress.last())

        val installed = repo.installed.first().single()
        assertEquals("BSB", installed.id)
        assertEquals(31 + 6 + 6 + 36, installed.verseCount)
        assertTrue("storage size is recorded", installed.storageBytes > 0)

        val john3 = (repo.loadChapter("BSB", "JHN", 3) as ChapterResult.Loaded).content
        assertEquals(36, john3.verses.size)
        val v16 = john3.verses.first { it.number == 16 }
        assertTrue(v16.plainText, v16.plainText.startsWith("For God so loved the world"))
        assertTrue("words of Jesus are marked", v16.segments.any { it.jesus })

        val psalm23 = (repo.loadChapter("BSB", "PSA", 23) as ChapterResult.Loaded).content
        assertTrue("psalm is poetry", psalm23.verses[0].segments.any { it.poem > 0 })

        val gen1 = (repo.loadChapter("BSB", "GEN", 1) as ChapterResult.Loaded).content
        assertEquals("The Creation", gen1.verses[0].heading)
        assertTrue(gen1.footnotes.isNotEmpty())

        val hits = repo.search("BSB", "only son", SearchScope.All)
        assertTrue(hits.any { it.bookId == "JHN" && it.verse == 16 })
        assertTrue(repo.search("BSB", "beginning", SearchScope.NewTestament).isEmpty())
        assertEquals("GEN", repo.search("BSB", "\"in the beginning\"", SearchScope.All).single().bookId)
        // The text uses curly apostrophes (mother’s); typing a straight one must still find it.
        assertEquals(4, repo.search("BSB", "mother's womb", SearchScope.All).single().verse)
        assertEquals(4, repo.search("BSB", "\"mother's womb\"", SearchScope.All).single().verse)
        // Words that are search operators in SQLite are searched as plain words.
        repo.search("BSB", "God NOT OR", SearchScope.All)

        // A missing chapter and the ESV without a key both fail with a message instead of crashing.
        assertTrue(repo.loadChapter("BSB", "REV", 1) is ChapterResult.Failed)
        assertTrue((repo.loadChapter(ESV_ID, "JHN", 3) as ChapterResult.Failed).needsSetup)

        repo.deleteTranslation("BSB") // also compacts the database
        assertTrue(repo.installed.first().isEmpty())
        assertTrue(repo.search("BSB", "God", SearchScope.All).isEmpty())
    }
}
