package com.offlinebible.app.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.offlinebible.app.AppContainer
import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.VerseRef
import com.offlinebible.app.ui.BackTopBar
import com.offlinebible.app.ui.theme.LocalReaderColors

private data class StudyItem(val ref: VerseRef, val time: Long, val note: String? = null, val color: Int? = null)

@Composable
fun StudyScreen(container: AppContainer, onOpen: (VerseRef) -> Unit, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val bookmarks by container.study.allBookmarks.collectAsState(emptyList())
    val highlights by container.study.allHighlights.collectAsState(emptyList())
    val notes by container.study.allNotes.collectAsState(emptyList())
    val items = when (tab) {
        0 -> bookmarks.map { StudyItem(VerseRef(it.bookId, it.chapter, it.verse), it.createdAt) }
        1 -> highlights.map { StudyItem(VerseRef(it.bookId, it.chapter, it.verse), it.createdAt, color = it.color) }
        else -> notes.map { StudyItem(VerseRef(it.bookId, it.chapter, it.verse), it.updatedAt, note = it.text) }
    }
    Scaffold(topBar = { BackTopBar("My study", onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                listOf("Bookmarks", "Highlights", "Notes").forEachIndexed { i, label ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
                }
            }
            if (items.isEmpty()) {
                Text(
                    "Nothing here yet. In the reader, tap a verse to highlight, bookmark or add a note.",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LazyColumn {
                items(items, key = { "${it.ref.bookId}.${it.ref.chapter}.${it.ref.verse}" }) { item ->
                    StudyRow(container, item, onOpen)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun StudyRow(container: AppContainer, item: StudyItem, onOpen: (VerseRef) -> Unit) {
    val translationId = container.settings.current.translationId
    val text by produceState<String?>(null, item.ref, translationId) {
        // Previews come from the device only; ESV previews are skipped rather than fetched.
        value = if (translationId == ESV_ID || translationId.isBlank()) null
        else container.bible.verseText(translationId, item.ref)
    }
    val colors = LocalReaderColors.current
    Row(
        Modifier.fillMaxWidth().clickable { onOpen(item.ref) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        item.color?.let { c ->
            Box(Modifier.padding(top = 4.dp, end = 12.dp).size(14.dp).background(colors.highlights.getOrElse(c) { colors.highlights[0] }.copy(alpha = 1f), CircleShape))
        }
        Column(Modifier.weight(1f)) {
            Text(
                "${Canon.book(item.ref.bookId).name} ${item.ref.chapter}:${item.ref.verse}",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
            item.note?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 2.dp)) }
            text?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        }
    }
}
