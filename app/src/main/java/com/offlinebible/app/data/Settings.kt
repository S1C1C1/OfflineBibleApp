package com.offlinebible.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { System, Light, Dark, Sepia }

data class Settings(
    val translationId: String = "",
    val lastBook: String = "JHN",
    val lastChapter: Int = 1,
    val fontSize: Int = 19,
    val lineHeight: Float = 1.55f,
    val theme: ThemeMode = ThemeMode.System,
    val redLetters: Boolean = true,
    val showVerseNumbers: Boolean = true,
    val showHeadings: Boolean = true,
    val serif: Boolean = true,
    val keepScreenOn: Boolean = false,
    val esvApiKey: String = "",
    val recent: List<String> = emptyList(),
)

/** Reader preferences and position, kept in SharedPreferences and exposed as a StateFlow. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(load())
    val settings: StateFlow<Settings> = state.asStateFlow()
    val current: Settings get() = state.value

    /** Thread-safe: downloads and the reader can both change settings at the same time. */
    @Synchronized
    fun update(transform: (Settings) -> Settings) {
        val next = transform(state.value)
        state.value = next
        prefs.edit()
            .putString("translationId", next.translationId)
            .putString("lastBook", next.lastBook)
            .putInt("lastChapter", next.lastChapter)
            .putInt("fontSize", next.fontSize)
            .putFloat("lineHeight", next.lineHeight)
            .putString("theme", next.theme.name)
            .putBoolean("redLetters", next.redLetters)
            .putBoolean("showVerseNumbers", next.showVerseNumbers)
            .putBoolean("showHeadings", next.showHeadings)
            .putBoolean("serif", next.serif)
            .putBoolean("keepScreenOn", next.keepScreenOn)
            .putString("esvApiKey", next.esvApiKey)
            .putString("recent", next.recent.joinToString(";"))
            .apply()
    }

    /** Records a chapter visit: saves the reading position and the recent-passages list. */
    fun visit(bookId: String, chapter: Int) = update { s ->
        val key = "$bookId.$chapter"
        s.copy(lastBook = bookId, lastChapter = chapter, recent = (listOf(key) + s.recent.filter { it != key }).take(15))
    }

    private fun load(): Settings {
        val d = Settings()
        return Settings(
            translationId = prefs.getString("translationId", d.translationId) ?: d.translationId,
            lastBook = prefs.getString("lastBook", d.lastBook) ?: d.lastBook,
            lastChapter = prefs.getInt("lastChapter", d.lastChapter),
            fontSize = prefs.getInt("fontSize", d.fontSize),
            lineHeight = prefs.getFloat("lineHeight", d.lineHeight),
            theme = runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: "") }.getOrDefault(d.theme),
            redLetters = prefs.getBoolean("redLetters", d.redLetters),
            showVerseNumbers = prefs.getBoolean("showVerseNumbers", d.showVerseNumbers),
            showHeadings = prefs.getBoolean("showHeadings", d.showHeadings),
            serif = prefs.getBoolean("serif", d.serif),
            keepScreenOn = prefs.getBoolean("keepScreenOn", d.keepScreenOn),
            esvApiKey = prefs.getString("esvApiKey", "") ?: "",
            recent = prefs.getString("recent", "")?.split(';')?.filter { it.isNotBlank() } ?: emptyList(),
        )
    }
}
