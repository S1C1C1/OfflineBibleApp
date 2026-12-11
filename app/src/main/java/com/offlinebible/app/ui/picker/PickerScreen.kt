package com.offlinebible.app.ui.picker

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.offlinebible.app.AppContainer
import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ReferenceParser
import com.offlinebible.app.data.VerseRef
import com.offlinebible.app.ui.BackTopBar

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun PickerScreen(container: AppContainer, onOpen: (VerseRef) -> Unit, onBack: () -> Unit) {
    val settings by container.settings.settings.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(settings.lastBook) }
    val parsed = remember(query) { ReferenceParser.parse(query) }
    val filter = Canon.norm(query)
    val books = if (query.isBlank() || parsed != null && query.any { it.isDigit() }) Canon.books
    else Canon.books.filter { Canon.norm(it.name).contains(filter) || it.aliases.any { a -> a.startsWith(filter) } }

    Scaffold(topBar = { BackTopBar("Go to", onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Book or reference") },
                        placeholder = { Text("e.g. John 3:16, ps 23, rom 8") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { parsed?.let(onOpen) }),
                    )
                    if (parsed != null) {
                        FilledTonalButton(onClick = { onOpen(parsed) }, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Open ${parsed.display()}")
                        }
                    }
                }
            }
            if (settings.recent.isNotEmpty() && query.isBlank()) {
                item {
                    Text("Recent", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp))
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(settings.recent) { key ->
                            val (b, c) = key.split('.').let { it[0] to (it.getOrNull(1)?.toIntOrNull() ?: 1) }
                            Canon.bookOrNull(b)?.let { book ->
                                AssistChip(onClick = { onOpen(VerseRef(b, c)) }, label = { Text("${book.name} $c") })
                            }
                        }
                    }
                }
            }
            books.groupBy { it.isNewTestament }.forEach { (nt, group) ->
                stickyHeader {
                    Surface(Modifier.fillMaxWidth(), tonalElevation = 2.dp) {
                        Text(
                            if (nt) "New Testament" else "Old Testament",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                items(group, key = { it.id }) { book ->
                    Column {
                        Row(
                            Modifier.fillMaxWidth().clickable { expanded = if (expanded == book.id) null else book.id }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(book.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Text("${book.chapterCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (expanded == book.id) {
                            FlowRow(Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                                for (c in 1..book.chapterCount) {
                                    val isCurrent = book.id == settings.lastBook && c == settings.lastChapter
                                    TextButton(
                                        onClick = { onOpen(VerseRef(book.id, c)) },
                                        modifier = Modifier.size(56.dp),
                                    ) {
                                        Text(
                                            "$c",
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            style = if (isCurrent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
