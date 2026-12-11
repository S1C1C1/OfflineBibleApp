package com.offlinebible.app.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.offlinebible.app.AppContainer
import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.SearchHit
import com.offlinebible.app.data.SearchScope
import com.offlinebible.app.data.VerseRef
import com.offlinebible.app.ui.BackTopBar
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(container: AppContainer, onOpen: (VerseRef) -> Unit, onBack: () -> Unit) {
    val settings by container.settings.settings.collectAsState()
    val installed by container.bible.installed.collectAsState(emptyList())
    var query by rememberSaveable { mutableStateOf("") }
    var scope by rememberSaveable { mutableStateOf(SearchScope.All) }
    var results by remember { mutableStateOf<List<SearchHit>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    // The ESV can't be stored in full, so search uses an installed translation instead.
    val searchIn = installed.firstOrNull { it.id == settings.translationId } ?: installed.firstOrNull()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    LaunchedEffect(query, scope, searchIn?.id) {
        if (query.trim().length < 2 || searchIn == null) { results = null; return@LaunchedEffect }
        delay(250)
        busy = true
        try {
            results = container.bible.search(searchIn.id, query, scope)
            failed = false
        } catch (e: android.database.SQLException) {
            // A query the search engine can't read: show no results rather than crash.
            results = emptyList()
            failed = true
        } finally {
            busy = false
        }
    }

    Scaffold(topBar = { BackTopBar("Search", onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(16.dp).focusRequester(focus),
                singleLine = true,
                placeholder = { Text("Words, or \"an exact phrase\"") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchScope.entries.forEach { s ->
                    FilterChip(
                        selected = scope == s,
                        onClick = { scope = s },
                        label = { Text(when (s) { SearchScope.All -> "Whole Bible"; SearchScope.OldTestament -> "Old Test."; SearchScope.NewTestament -> "New Test." }) },
                    )
                }
            }
            val note = when {
                searchIn == null -> "Download a translation to search offline."
                settings.translationId == ESV_ID -> "Searching ${searchIn.shortName}: the ESV can't be stored in full, so it can't be searched offline."
                else -> "Searching ${searchIn.shortName}"
            }
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            results?.let { hits ->
                Text(
                    when {
                        failed -> "Couldn't search for that. Try different words."
                        hits.size >= 500 -> "Showing the first 500 verses"
                        hits.size == 1 -> "1 verse"
                        else -> "${hits.size} verses"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                val terms = remember(query) { query.lowercase().split(Regex("[^\\p{L}\\p{N}']+")).filter { it.length > 1 } }
                LazyColumn {
                    items(hits, key = { "${it.bookId}.${it.chapter}.${it.verse}" }) { hit ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onOpen(VerseRef(hit.bookId, hit.chapter, hit.verse)) }
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Text("${Canon.book(hit.bookId).name} ${hit.chapter}:${hit.verse}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(emphasize(hit.text, terms), style = MaterialTheme.typography.bodyMedium)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

/** Bolds words that start with any search term. */
private fun emphasize(text: String, terms: List<String>): AnnotatedString = buildAnnotatedString {
    val words = Regex("[\\p{L}\\p{N}']+|[^\\p{L}\\p{N}']+").findAll(text)
    for (w in words) {
        val lower = w.value.lowercase()
        if (terms.any { lower.startsWith(it) }) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(w.value) }
        else append(w.value)
    }
}
