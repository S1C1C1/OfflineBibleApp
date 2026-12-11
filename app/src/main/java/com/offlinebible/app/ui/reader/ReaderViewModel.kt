package com.offlinebible.app.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.offlinebible.app.AppContainer
import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ChapterRef
import com.offlinebible.app.data.ChapterResult
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.ReadableTranslation
import com.offlinebible.app.data.Settings
import com.offlinebible.app.data.VerseRef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A request to show a chapter, optionally scrolled to and flashing a verse. */
data class Jump(val index: Int, val verse: Int?, val id: Long = System.nanoTime())

class ReaderViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<Settings> = c.settings.settings
    val translations: StateFlow<List<ReadableTranslation>> =
        c.bible.readable.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _jump = MutableStateFlow(
        Jump(Canon.globalIndex(ChapterRef(c.settings.current.lastBook, c.settings.current.lastChapter)), null)
    )
    /** Where the pager should be. Changed by "go to", search results, bookmarks, etc. */
    val jump: StateFlow<Jump> = _jump.asStateFlow()

    private val _selection = MutableStateFlow<Set<Int>>(emptySet())
    val selection: StateFlow<Set<Int>> = _selection.asStateFlow()

    private val _reload = MutableStateFlow(0)
    val reload: StateFlow<Int> = _reload.asStateFlow()

    init {
        // Keep the chosen translation valid: if it was deleted (or none chosen yet), fall back to an
        // installed one, else to the ESV when a key is set. Reads the database flow, not the
        // StateFlow above, so its empty initial value never resets the choice.
        viewModelScope.launch {
            c.bible.readable.collect { list ->
                val current = c.settings.current.translationId
                if (list.none { it.id == current && (!it.isEsv || c.settings.current.esvApiKey.isNotBlank()) }) {
                    val fallback = list.firstOrNull { !it.isEsv }?.id
                        ?: if (c.settings.current.esvApiKey.isNotBlank()) ESV_ID else ""
                    if (fallback != current) c.settings.update { it.copy(translationId = fallback) }
                }
            }
        }
    }

    fun goTo(ref: VerseRef) {
        _selection.value = emptySet()
        _jump.value = Jump(Canon.globalIndex(ChapterRef(ref.bookId, ref.chapter)), ref.verse)
    }

    fun onPageShown(index: Int) {
        val ref = Canon.chapterAt(index)
        if (ref.bookId != c.settings.current.lastBook || ref.chapter != c.settings.current.lastChapter) {
            _selection.value = emptySet()
        }
        c.settings.visit(ref.bookId, ref.chapter)
    }

    fun setTranslation(id: String) = c.settings.update { it.copy(translationId = id) }

    suspend fun load(translationId: String, index: Int): ChapterResult {
        val ref = Canon.chapterAt(index)
        return c.bible.loadChapter(translationId, ref.bookId, ref.chapter)
    }

    fun retry() { _reload.value++ }

    // --- Verse selection and study actions ---
    fun toggle(verse: Int) {
        _selection.value = _selection.value.let { if (verse in it) it - verse else it + verse }
    }
    fun clearSelection() { _selection.value = emptySet() }

    fun highlights(book: String, chapter: Int) = c.study.highlights(book, chapter)
    fun bookmarks(book: String, chapter: Int) = c.study.bookmarks(book, chapter)
    fun notes(book: String, chapter: Int) = c.study.notes(book, chapter)

    fun highlight(ref: ChapterRef, color: Int?) = viewModelScope.launch {
        c.study.setHighlight(ref.bookId, ref.chapter, _selection.value.toList(), color)
        clearSelection()
    }

    fun bookmark(ref: ChapterRef, on: Boolean) = viewModelScope.launch {
        c.study.setBookmarked(ref.bookId, ref.chapter, _selection.value.toList(), on)
        clearSelection()
    }

    fun saveNote(ref: ChapterRef, verse: Int, text: String) = viewModelScope.launch {
        c.study.saveNote(ref.bookId, ref.chapter, verse, text)
        clearSelection()
    }

    suspend fun compare(ref: VerseRef): List<Pair<ReadableTranslation, String?>> =
        translations.value.map { t -> t to runCatching { c.bible.verseText(t.id, ref) }.getOrNull() }

    companion object {
        fun factory(c: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer { ReaderViewModel(c) }
        }
    }
}
