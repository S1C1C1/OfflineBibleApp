package com.offlinebible.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import com.offlinebible.app.data.db.BibleDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Upgrading from v0.1.0 (database version 1) must keep installed translations and notes. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), BibleDatabase::class.java)

    @Test fun version1To2KeepsData() {
        helper.createDatabase("migration-test", 1).apply {
            execSQL(
                "INSERT INTO translations (id, name, shortName, languageName, licenseUrl, licenseSummary, verseCount, installedAt) " +
                    "VALUES ('BSB', 'Berean Standard Bible', 'BSB', 'English', NULL, 'Public domain', 31086, 1)"
            )
            execSQL("INSERT INTO notes (bookId, chapter, verse, text, updatedAt) VALUES ('JHN', 3, 16, 'note', 1)")
            close()
        }
        val db = helper.runMigrationsAndValidate("migration-test", 2, true)
        db.query("SELECT storageBytes, verseCount FROM translations WHERE id = 'BSB'").use {
            it.moveToFirst()
            assertEquals(0L, it.getLong(0))
            assertEquals(31086, it.getInt(1))
        }
        db.query("SELECT text FROM notes").use { it.moveToFirst(); assertEquals("note", it.getString(0)) }
    }
}
