package com.offlinebible.app

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.offlinebible.app.data.db.BibleDatabase
import com.offlinebible.app.data.db.StudyDataMover
import com.offlinebible.app.data.db.StudyDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Upgrading from v0.1.0 (database 1) or v0.2.0 (database 2) must keep texts, search and notes. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BibleDatabase::class.java)

    private fun seedVersion1(name: String) = helper.createDatabase(name, 1).apply {
        execSQL(
            "INSERT INTO translations (id, name, shortName, languageName, licenseUrl, licenseSummary, verseCount, installedAt) " +
                "VALUES ('BSB', 'Berean Standard Bible', 'BSB', 'English', NULL, 'Public domain', 2, 1)"
        )
        execSQL(
            "INSERT INTO verses (translationId, bookId, bookOrder, chapter, verse, text, content, heading, paragraph) VALUES " +
                "('BSB', 'JHN', 43, 3, 4, 'Can he enter his mother’s womb a second time to be born?', '', NULL, 0)," +
                "('BSB', 'JHN', 43, 3, 16, 'For God so loved the world', '', NULL, 0)"
        )
        execSQL("INSERT INTO notes (bookId, chapter, verse, text, updatedAt) VALUES ('JHN', 3, 16, 'my note', 1)")
        execSQL("INSERT INTO highlights (bookId, chapter, verse, color, createdAt) VALUES ('JHN', 3, 16, 2, 1)")
        execSQL("INSERT INTO bookmarks (bookId, chapter, verse, createdAt) VALUES ('JHN', 3, 4, 1)")
        close()
    }

    private fun search(db: androidx.sqlite.db.SupportSQLiteDatabase, query: String): List<Int> =
        db.query("SELECT verses.verse FROM verses JOIN verses_fts ON verses.rowId = verses_fts.rowid WHERE verses_fts MATCH ? ORDER BY verse", arrayOf(query)).use { c ->
            buildList { while (c.moveToNext()) add(c.getInt(0)) }
        }

    @Test fun version2To3RebuildsSearch() {
        seedVersion1("from-v2")
        helper.runMigrationsAndValidate("from-v2", 2, true).close()
        val db = helper.runMigrationsAndValidate("from-v2", 3, false, BibleDatabase.MIGRATION_2_3)
        assertEquals(listOf(4), search(db, "mother"))
    }

    @Test fun version1To3KeepsDataAndRebuildsSearch() {
        seedVersion1("from-v1")
        // validateDroppedTables = false: the old study tables are left on purpose for StudyDataMover.
        val db = helper.runMigrationsAndValidate("from-v1", 3, false, BibleDatabase.MIGRATION_2_3)
        db.query("SELECT storageBytes, verseCount FROM translations WHERE id = 'BSB'").use {
            it.moveToFirst(); assertEquals(0L, it.getLong(0)); assertEquals(2, it.getInt(1))
        }
        // unicode61 splits "mother’s" at the curly apostrophe and ignores case.
        assertEquals(listOf(4), search(db, "mother"))
        assertEquals(listOf(16), search(db, "GOD"))
        // The old study tables stay until StudyDataMover copies them.
        db.query("SELECT text FROM notes").use { it.moveToFirst(); assertEquals("my note", it.getString(0)) }
    }

    @Test fun studyDataMovesToItsOwnDatabase() = runBlocking {
        seedVersion1("move-test")
        helper.runMigrationsAndValidate("move-test", 3, false, BibleDatabase.MIGRATION_2_3).close()

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bible = Room.databaseBuilder(context, BibleDatabase::class.java, "move-test")
            .addMigrations(BibleDatabase.MIGRATION_2_3).build()
        val study = Room.inMemoryDatabaseBuilder(context, StudyDatabase::class.java).build()
        StudyDataMover(bible, study).run()

        assertEquals("my note", study.study().observeAllNotes().first().single().text)
        assertEquals(2, study.study().observeAllHighlights().first().single().color)
        assertEquals(4, study.study().observeAllBookmarks().first().single().verse)
        bible.openHelper.writableDatabase.query("SELECT count(*) FROM sqlite_master WHERE name IN ('notes','highlights','bookmarks')").use {
            it.moveToFirst(); assertEquals(0, it.getInt(0))
        }
        StudyDataMover(bible, study).run() // running again changes nothing
        assertEquals(1, study.study().observeAllNotes().first().size)
        bible.close(); study.close()
    }

    @Test fun freshVersion3HasNoOldStudyTables() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bible = Room.inMemoryDatabaseBuilder(context, BibleDatabase::class.java).build()
        bible.openHelper.writableDatabase.query("SELECT count(*) FROM sqlite_master WHERE name = 'notes'").use {
            it.moveToFirst(); assertEquals(0, it.getInt(0))
        }
        bible.close()
    }
}
