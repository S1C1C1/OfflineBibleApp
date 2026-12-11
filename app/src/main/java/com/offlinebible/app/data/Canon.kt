package com.offlinebible.app.data

/**
 * The 66-book Protestant canon with per-chapter verse counts. Used for navigation,
 * reference parsing and the ESV cache's "half a book" rule. Book ids are the
 * standard USFM codes used by bible.helloao.org.
 */
class Book(
    val id: String,
    val name: String,
    val abbreviation: String,
    val order: Int,
    val verseCounts: IntArray,
    val aliases: List<String>,
) {
    val chapterCount: Int get() = verseCounts.size
    val totalVerses: Int get() = verseCounts.sum()
    val isNewTestament: Boolean get() = order >= 40
    fun versesIn(chapter: Int): Int = verseCounts.getOrElse(chapter - 1) { 0 }
}

/** A chapter's position in the whole Bible, 0 until [Canon.totalChapters]. */
data class ChapterRef(val bookId: String, val chapter: Int)

object Canon {
    val books: List<Book> = listOf(
        Book("GEN", "Genesis", "GEN", 1, intArrayOf(31, 25, 24, 26, 32, 22, 24, 22, 29, 32, 32, 20, 18, 24, 21, 16, 27, 33, 38, 18, 34, 24, 20, 67, 34, 35, 46, 22, 35, 43, 55, 32, 20, 31, 29, 43, 36, 30, 23, 23, 57, 38, 34, 34, 28, 34, 31, 22, 33, 26), listOf("ge", "gen", "gn")),
        Book("EXO", "Exodus", "EXO", 2, intArrayOf(22, 25, 22, 31, 23, 30, 25, 32, 35, 29, 10, 51, 22, 31, 27, 36, 16, 27, 25, 26, 36, 31, 33, 18, 40, 37, 21, 43, 46, 38, 18, 35, 23, 35, 35, 38, 29, 31, 43, 38), listOf("ex", "exo", "exod")),
        Book("LEV", "Leviticus", "LEV", 3, intArrayOf(17, 16, 17, 35, 19, 30, 38, 36, 24, 20, 47, 8, 59, 57, 33, 34, 16, 30, 37, 27, 24, 33, 44, 23, 55, 46, 34), listOf("le", "lev", "lv")),
        Book("NUM", "Numbers", "NUM", 4, intArrayOf(54, 34, 51, 49, 31, 27, 89, 26, 23, 36, 35, 16, 33, 45, 41, 50, 13, 32, 22, 29, 35, 41, 30, 25, 18, 65, 23, 31, 40, 16, 54, 42, 56, 29, 34, 13), listOf("nb", "nm", "nu", "num")),
        Book("DEU", "Deuteronomy", "DEU", 5, intArrayOf(46, 37, 29, 49, 33, 25, 26, 20, 29, 22, 32, 32, 18, 29, 23, 22, 20, 22, 21, 20, 23, 30, 25, 22, 19, 19, 26, 68, 29, 20, 30, 52, 29, 12), listOf("de", "deu", "deut", "dt")),
        Book("JOS", "Joshua", "JOS", 6, intArrayOf(18, 24, 17, 24, 15, 27, 26, 35, 27, 43, 23, 24, 33, 15, 63, 10, 18, 28, 51, 9, 45, 34, 16, 33), listOf("jos", "josh", "jsh")),
        Book("JDG", "Judges", "JDG", 7, intArrayOf(36, 23, 31, 24, 31, 40, 25, 35, 57, 18, 40, 15, 25, 20, 20, 31, 13, 31, 30, 48, 25), listOf("jdg", "jdgs", "jg", "judg")),
        Book("RUT", "Ruth", "RUT", 8, intArrayOf(22, 23, 18, 22), listOf("rth", "ru", "rut", "ruth")),
        Book("1SA", "1 Samuel", "1SA", 9, intArrayOf(28, 36, 21, 22, 12, 21, 17, 22, 27, 27, 15, 25, 23, 52, 35, 23, 58, 30, 24, 42, 15, 23, 29, 22, 44, 25, 12, 25, 11, 31, 13), listOf("1s", "1sa", "1sam", "1sm")),
        Book("2SA", "2 Samuel", "2SA", 10, intArrayOf(27, 32, 39, 12, 25, 23, 29, 18, 13, 19, 27, 31, 39, 33, 37, 23, 29, 33, 43, 26, 22, 51, 39, 25), listOf("2s", "2sa", "2sam", "2sm")),
        Book("1KI", "1 Kings", "1KI", 11, intArrayOf(53, 46, 28, 34, 18, 38, 51, 66, 28, 29, 43, 33, 34, 31, 34, 34, 24, 46, 21, 43, 29, 53), listOf("1k", "1kg", "1kgs", "1ki")),
        Book("2KI", "2 Kings", "2KI", 12, intArrayOf(18, 25, 27, 44, 27, 33, 20, 29, 37, 36, 21, 21, 25, 29, 38, 20, 41, 37, 37, 21, 26, 20, 37, 20, 30), listOf("2k", "2kg", "2kgs", "2ki")),
        Book("1CH", "1 Chronicles", "1CH", 13, intArrayOf(54, 55, 24, 43, 26, 81, 40, 40, 44, 14, 47, 40, 14, 17, 29, 43, 27, 17, 19, 8, 30, 19, 32, 31, 31, 32, 34, 21, 30), listOf("1ch", "1chr", "1chron")),
        Book("2CH", "2 Chronicles", "2CH", 14, intArrayOf(17, 18, 17, 22, 14, 42, 22, 18, 31, 19, 23, 16, 22, 15, 19, 14, 19, 34, 11, 37, 20, 12, 21, 27, 28, 23, 9, 27, 36, 27, 21, 33, 25, 33, 27, 23), listOf("2ch", "2chr", "2chron")),
        Book("EZR", "Ezra", "EZR", 15, intArrayOf(11, 70, 13, 24, 17, 22, 28, 36, 15, 44), listOf("ezr", "ezra")),
        Book("NEH", "Nehemiah", "NEH", 16, intArrayOf(11, 20, 32, 23, 19, 19, 73, 18, 38, 39, 36, 47, 31), listOf("ne", "neh")),
        Book("EST", "Esther", "EST", 17, intArrayOf(22, 23, 15, 17, 14, 14, 10, 17, 32, 3), listOf("es", "est", "esth")),
        Book("JOB", "Job", "JOB", 18, intArrayOf(22, 13, 26, 21, 27, 30, 21, 22, 35, 22, 20, 25, 28, 22, 35, 22, 16, 21, 29, 29, 34, 30, 17, 25, 6, 14, 23, 28, 25, 31, 40, 22, 33, 37, 16, 33, 24, 41, 30, 24, 34, 17), listOf("jb", "job")),
        Book("PSA", "Psalms", "PSA", 19, intArrayOf(6, 12, 8, 8, 12, 10, 17, 9, 20, 18, 7, 8, 6, 7, 5, 11, 15, 50, 14, 9, 13, 31, 6, 10, 22, 12, 14, 9, 11, 12, 24, 11, 22, 22, 28, 12, 40, 22, 13, 17, 13, 11, 5, 26, 17, 11, 9, 14, 20, 23, 19, 9, 6, 7, 23, 13, 11, 11, 17, 12, 8, 12, 11, 10, 13, 20, 7, 35, 36, 5, 24, 20, 28, 23, 10, 12, 20, 72, 13, 19, 16, 8, 18, 12, 13, 17, 7, 18, 52, 17, 16, 15, 5, 23, 11, 13, 12, 9, 9, 5, 8, 28, 22, 35, 45, 48, 43, 13, 31, 7, 10, 10, 9, 8, 18, 19, 2, 29, 176, 7, 8, 9, 4, 8, 5, 6, 5, 6, 8, 8, 3, 18, 3, 3, 21, 26, 9, 8, 24, 13, 10, 7, 12, 15, 21, 10, 20, 14, 9, 6), listOf("ps", "psa", "psalm", "psm", "pss")),
        Book("PRO", "Proverbs", "PRO", 20, intArrayOf(33, 22, 35, 27, 23, 35, 27, 36, 18, 32, 31, 28, 25, 35, 33, 33, 28, 24, 29, 30, 31, 29, 35, 34, 28, 28, 27, 28, 27, 33, 31), listOf("pr", "pro", "prov", "prv")),
        Book("ECC", "Ecclesiastes", "ECC", 21, intArrayOf(18, 26, 22, 16, 20, 12, 29, 17, 18, 20, 10, 14), listOf("ec", "ecc", "eccl", "ecclesiastes", "qoh")),
        Book("SNG", "Song of Solomon", "SNG", 22, intArrayOf(17, 17, 11, 16, 16, 13, 13, 14), listOf("canticles", "sng", "so", "song", "songofsolomon", "songofsongs", "sos")),
        Book("ISA", "Isaiah", "ISA", 23, intArrayOf(31, 22, 26, 6, 30, 13, 25, 22, 21, 34, 16, 6, 22, 32, 9, 14, 14, 7, 25, 6, 17, 25, 18, 23, 12, 21, 13, 29, 24, 33, 9, 20, 24, 17, 10, 22, 38, 22, 8, 31, 29, 25, 28, 28, 25, 13, 15, 22, 26, 11, 23, 15, 12, 17, 13, 12, 21, 14, 21, 22, 11, 12, 19, 12, 25, 24), listOf("is", "isa")),
        Book("JER", "Jeremiah", "JER", 24, intArrayOf(19, 37, 25, 31, 31, 30, 34, 22, 26, 25, 23, 17, 27, 22, 21, 21, 27, 23, 15, 18, 14, 30, 40, 10, 38, 24, 22, 17, 32, 24, 40, 44, 26, 22, 19, 32, 21, 28, 18, 16, 18, 22, 13, 30, 5, 28, 7, 47, 39, 46, 64, 34), listOf("je", "jer", "jr")),
        Book("LAM", "Lamentations", "LAM", 25, intArrayOf(22, 22, 66, 22, 22), listOf("la", "lam")),
        Book("EZK", "Ezekiel", "EZK", 26, intArrayOf(28, 10, 27, 17, 17, 14, 27, 18, 11, 22, 25, 28, 23, 23, 8, 63, 24, 32, 14, 49, 32, 31, 49, 27, 17, 21, 36, 26, 21, 26, 18, 32, 33, 31, 15, 38, 28, 23, 29, 49, 26, 20, 27, 31, 25, 24, 23, 35), listOf("eze", "ezek", "ezk")),
        Book("DAN", "Daniel", "DAN", 27, intArrayOf(21, 49, 30, 37, 31, 28, 28, 27, 27, 21, 45, 13), listOf("da", "dan", "dn")),
        Book("HOS", "Hosea", "HOS", 28, intArrayOf(11, 23, 5, 19, 15, 11, 16, 14, 17, 15, 12, 14, 16, 9), listOf("ho", "hos")),
        Book("JOL", "Joel", "JOL", 29, intArrayOf(20, 32, 21), listOf("jl", "joel", "jol")),
        Book("AMO", "Amos", "AMO", 30, intArrayOf(15, 16, 15, 13, 27, 14, 17, 14, 15), listOf("am", "amo", "amos")),
        Book("OBA", "Obadiah", "OBA", 31, intArrayOf(21), listOf("ob", "oba", "obad")),
        Book("JON", "Jonah", "JON", 32, intArrayOf(17, 10, 10, 11), listOf("jnh", "jon", "jonah")),
        Book("MIC", "Micah", "MIC", 33, intArrayOf(16, 13, 12, 13, 15, 16, 20), listOf("mi", "mic")),
        Book("NAM", "Nahum", "NAM", 34, intArrayOf(15, 13, 19), listOf("na", "nah", "nam")),
        Book("HAB", "Habakkuk", "HAB", 35, intArrayOf(17, 20, 19), listOf("hab", "hb")),
        Book("ZEP", "Zephaniah", "ZEP", 36, intArrayOf(18, 15, 20), listOf("zep", "zeph", "zp")),
        Book("HAG", "Haggai", "HAG", 37, intArrayOf(15, 23), listOf("hag", "hg")),
        Book("ZEC", "Zechariah", "ZEC", 38, intArrayOf(21, 13, 10, 14, 11, 15, 14, 23, 17, 12, 17, 14, 9, 21), listOf("zc", "zec", "zech")),
        Book("MAL", "Malachi", "MAL", 39, intArrayOf(14, 17, 18, 6), listOf("mal", "ml")),
        Book("MAT", "Matthew", "MAT", 40, intArrayOf(25, 23, 17, 25, 48, 34, 29, 34, 38, 42, 30, 50, 58, 36, 39, 28, 26, 34, 30, 34, 46, 46, 38, 51, 46, 75, 66, 20), listOf("mat", "matt", "mt")),
        Book("MRK", "Mark", "MRK", 41, intArrayOf(45, 28, 35, 41, 43, 56, 36, 38, 48, 52, 32, 44, 37, 72, 46, 20), listOf("mark", "mk", "mr", "mrk")),
        Book("LUK", "Luke", "LUK", 42, intArrayOf(80, 52, 38, 44, 39, 49, 50, 56, 62, 42, 54, 59, 35, 35, 32, 31, 36, 43, 48, 47, 38, 71, 55, 53), listOf("lk", "luk", "luke")),
        Book("JHN", "John", "JHN", 43, intArrayOf(51, 25, 36, 54, 46, 71, 53, 59, 41, 42, 57, 50, 38, 31, 27, 33, 26, 40, 42, 31, 25), listOf("jhn", "jn", "jo", "john")),
        Book("ACT", "Acts", "ACT", 44, intArrayOf(26, 47, 26, 37, 42, 15, 60, 39, 43, 48, 30, 25, 52, 28, 40, 40, 34, 28, 41, 38, 40, 30, 35, 26, 27, 32, 44, 30), listOf("ac", "act", "acts")),
        Book("ROM", "Romans", "ROM", 45, intArrayOf(32, 29, 31, 25, 21, 23, 25, 39, 33, 21, 36, 21, 14, 23, 33, 26), listOf("rm", "ro", "rom")),
        Book("1CO", "1 Corinthians", "1CO", 46, intArrayOf(31, 16, 23, 21, 13, 20, 40, 13, 27, 33, 34, 31, 13, 40, 58, 24), listOf("1co", "1cor")),
        Book("2CO", "2 Corinthians", "2CO", 47, intArrayOf(24, 17, 18, 18, 21, 18, 16, 24, 15, 18, 33, 21, 14), listOf("2co", "2cor")),
        Book("GAL", "Galatians", "GAL", 48, intArrayOf(24, 21, 29, 31, 26, 18), listOf("ga", "gal")),
        Book("EPH", "Ephesians", "EPH", 49, intArrayOf(23, 22, 21, 32, 33, 24), listOf("eph", "ephes")),
        Book("PHP", "Philippians", "PHP", 50, intArrayOf(30, 30, 21, 23), listOf("phil", "php", "pp")),
        Book("COL", "Colossians", "COL", 51, intArrayOf(29, 23, 25, 18), listOf("co", "col")),
        Book("1TH", "1 Thessalonians", "1TH", 52, intArrayOf(10, 20, 13, 18, 28), listOf("1th", "1thes", "1thess")),
        Book("2TH", "2 Thessalonians", "2TH", 53, intArrayOf(12, 17, 18), listOf("2th", "2thes", "2thess")),
        Book("1TI", "1 Timothy", "1TI", 54, intArrayOf(20, 15, 16, 16, 25, 21), listOf("1ti", "1tim", "1tm")),
        Book("2TI", "2 Timothy", "2TI", 55, intArrayOf(18, 26, 17, 22), listOf("2ti", "2tim", "2tm")),
        Book("TIT", "Titus", "TIT", 56, intArrayOf(16, 15, 15), listOf("tit", "titus")),
        Book("PHM", "Philemon", "PHM", 57, intArrayOf(25), listOf("philem", "phlm", "phm")),
        Book("HEB", "Hebrews", "HEB", 58, intArrayOf(14, 18, 19, 16, 14, 20, 28, 13, 28, 39, 40, 29, 25), listOf("he", "heb")),
        Book("JAS", "James", "JAS", 59, intArrayOf(27, 26, 18, 17, 20), listOf("jam", "james", "jas", "jm")),
        Book("1PE", "1 Peter", "1PE", 60, intArrayOf(25, 25, 22, 19, 14), listOf("1p", "1pe", "1pet", "1pt")),
        Book("2PE", "2 Peter", "2PE", 61, intArrayOf(21, 22, 18), listOf("2p", "2pe", "2pet", "2pt")),
        Book("1JN", "1 John", "1JN", 62, intArrayOf(10, 29, 24, 21, 21), listOf("1jhn", "1jn", "1jo", "1john")),
        Book("2JN", "2 John", "2JN", 63, intArrayOf(13), listOf("2jhn", "2jn", "2jo", "2john")),
        Book("3JN", "3 John", "3JN", 64, intArrayOf(14), listOf("3jhn", "3jn", "3jo", "3john")),
        Book("JUD", "Jude", "JUD", 65, intArrayOf(25), listOf("jd", "jud", "jude")),
        Book("REV", "Revelation", "REV", 66, intArrayOf(20, 29, 22, 11, 14, 17, 17, 13, 21, 11, 19, 17, 18, 20, 8, 21, 18, 24, 21, 15, 27, 21), listOf("apocalypse", "re", "rev", "revelation", "rv"))

    )

    private val byId = books.associateBy { it.id }
    private val chapterStart: IntArray = IntArray(books.size).also { arr ->
        var running = 0
        books.forEachIndexed { i, b -> arr[i] = running; running += b.chapterCount }
    }
    val totalChapters: Int = books.sumOf { it.chapterCount }

    fun book(id: String): Book = byId[id] ?: error("Unknown book $id")
    fun bookOrNull(id: String): Book? = byId[id]

    fun globalIndex(ref: ChapterRef): Int {
        val b = book(ref.bookId)
        return chapterStart[b.order - 1] + (ref.chapter - 1).coerceIn(0, b.chapterCount - 1)
    }

    fun chapterAt(index: Int): ChapterRef {
        val i = index.coerceIn(0, totalChapters - 1)
        var bookIdx = chapterStart.indexOfLast { it <= i }
        if (bookIdx < 0) bookIdx = 0
        return ChapterRef(books[bookIdx].id, i - chapterStart[bookIdx] + 1)
    }

    private val aliasMap: Map<String, Book> by lazy {
        val m = HashMap<String, Book>()
        for (b in books) {
            m[norm(b.name)] = b
            m[norm(b.id)] = b
            b.aliases.forEach { m[norm(it)] = b }
        }
        // Common spellings for numbered books: "first john", "i john", "1st john".
        for (b in books) {
            val first = b.name.firstOrNull()
            if (first != null && first.isDigit()) {
                val rest = norm(b.name.drop(1))
                val roman = "i".repeat(first.digitToInt())
                val word = listOf("", "first", "second", "third")[first.digitToInt()]
                val ord = listOf("", "1st", "2nd", "3rd")[first.digitToInt()]
                m[roman + rest] = b; m[word + rest] = b; m[ord + rest] = b
            }
        }
        m["psalm"] = book("PSA")
        m
    }

    fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    /** Finds a book from a typed name: exact alias first, then unique prefix of a full name. */
    fun findBook(query: String): Book? {
        val q = norm(query)
        if (q.isEmpty()) return null
        aliasMap[q]?.let { return it }
        val prefix = books.filter { norm(it.name).startsWith(q) }
        return prefix.firstOrNull()
    }
}
