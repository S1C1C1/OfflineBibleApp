package com.offlinebible.app

import com.offlinebible.app.data.esv.EsvCachePolicy
import com.offlinebible.app.data.esv.EsvCachePolicy.Entry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EsvCachePolicyTest {
    private val totals = mapOf("GEN" to 1533, "JHN" to 879, "JUD" to 25, "PHM" to 25, "PSA" to 2461)
    private fun plan(existing: List<Entry>, incoming: Entry) = EsvCachePolicy.plan(existing, incoming) { totals.getValue(it) }

    @Test fun storesWhenUnderLimits() {
        val p = plan(emptyList(), Entry("JHN", 3, 36, 1))
        assertTrue(p.store); assertTrue(p.evict.isEmpty())
    }

    @Test fun neverStoresAOneChapterBook() {
        assertFalse(plan(emptyList(), Entry("JUD", 1, 25, 1)).store)
    }

    @Test fun evictsOldestToStayUnder500() {
        val existing = listOf(
            Entry("GEN", 1, 31, 10), Entry("PSA", 119, 176, 20), Entry("GEN", 24, 67, 30),
            Entry("PSA", 78, 72, 40), Entry("JHN", 6, 71, 50), Entry("PSA", 89, 52, 60),
        ) // 469 verses
        val p = plan(existing, Entry("JHN", 1, 51, 100))
        assertTrue(p.store)
        assertEquals(listOf(Entry("GEN", 1, 31, 10)), p.evict)
        assertTrue(existing.sumOf { it.verses } - p.evict.sumOf { it.verses } + 51 <= 500)
    }

    @Test fun evictsSameBookToStayUnderHalfABook() {
        // John has 879 verses, so at most 439 may be stored.
        val existing = (1..10).map { Entry("JHN", it, 40, it.toLong()) } // 400 verses of John
        val p = plan(existing, Entry("JHN", 11, 57, 100))
        assertTrue(p.store)
        assertEquals(listOf(Entry("JHN", 1, 40, 1L)), p.evict)
    }

    @Test fun rereadingACachedChapterDoesNotCountTwice() {
        val existing = listOf(Entry("JHN", 3, 36, 1))
        val p = plan(existing, Entry("JHN", 3, 36, 5))
        assertTrue(p.store); assertTrue(p.evict.isEmpty())
    }
}
