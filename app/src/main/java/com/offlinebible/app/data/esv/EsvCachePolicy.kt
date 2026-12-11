package com.offlinebible.app.data.esv

/**
 * Crossway's ESV API conditions: "You may not locally store more than 500 verses or one-half of
 * any book of the Bible (whichever is less)." This decides which cached chapters to drop
 * (least recently read first) so a newly read chapter can be kept without breaking that rule,
 * or says not to keep it at all (for example a one-chapter book such as Jude).
 */
object EsvCachePolicy {
    const val MAX_VERSES = 500

    data class Entry(val bookId: String, val chapter: Int, val verses: Int, val lastAccess: Long)
    data class Plan(val store: Boolean, val evict: List<Entry>)

    fun plan(existing: List<Entry>, incoming: Entry, bookTotal: (String) -> Int): Plan {
        val bookLimit = bookTotal(incoming.bookId) / 2 // "more than one-half" is not allowed
        if (incoming.verses > MAX_VERSES || incoming.verses > bookLimit) return Plan(false, emptyList())

        val kept = existing
            .filterNot { it.bookId == incoming.bookId && it.chapter == incoming.chapter }
            .sortedBy { it.lastAccess }
            .toMutableList()
        val evict = mutableListOf<Entry>()

        while (kept.filter { it.bookId == incoming.bookId }.sumOf { it.verses } + incoming.verses > bookLimit) {
            val oldest = kept.first { it.bookId == incoming.bookId }
            kept.remove(oldest); evict += oldest
        }
        while (kept.sumOf { it.verses } + incoming.verses > MAX_VERSES) {
            val oldest = kept.removeAt(0)
            evict += oldest
        }
        return Plan(true, evict)
    }
}
