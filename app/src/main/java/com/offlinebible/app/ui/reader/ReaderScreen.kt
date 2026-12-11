package com.offlinebible.app.ui.reader

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.offlinebible.app.data.Canon
import com.offlinebible.app.data.ChapterContent
import com.offlinebible.app.data.ChapterRef
import com.offlinebible.app.data.ChapterResult
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.ReadableTranslation
import com.offlinebible.app.data.Segment
import com.offlinebible.app.data.Settings
import com.offlinebible.app.data.VerseBlock
import com.offlinebible.app.data.VerseRef
import com.offlinebible.app.ui.Routes
import com.offlinebible.app.ui.theme.HighlightNames
import com.offlinebible.app.ui.theme.LocalReaderColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(vm: ReaderViewModel, navigate: (String) -> Unit) {
    val settings by vm.settings.collectAsState()
    val translations by vm.translations.collectAsState()
    val jump by vm.jump.collectAsState()
    val selection by vm.selection.collectAsState()
    val pager = rememberPagerState(initialPage = jump.index) { Canon.totalChapters }
    val loaded = remember { mutableStateMapOf<Int, ChapterContent>() }

    LaunchedEffect(jump) { if (pager.currentPage != jump.index) pager.scrollToPage(jump.index) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { vm.onPageShown(it) } }

    val currentRef = Canon.chapterAt(pager.currentPage)
    val current = translations.firstOrNull { it.id == settings.translationId }
    var noteFor by remember { mutableStateOf<Int?>(null) }
    var compareFor by remember { mutableStateOf<VerseRef?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TextButton(onClick = { navigate(Routes.PICKER) }) {
                        Text(
                            "${Canon.book(currentRef.bookId).name} ${currentRef.chapter}",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Choose book and chapter")
                    }
                },
                actions = {
                    TranslationMenu(current, translations, onPick = vm::setTranslation, onManage = { navigate(Routes.TRANSLATIONS) })
                    IconButton(onClick = { navigate(Routes.SEARCH) }) { Icon(Icons.Default.Search, "Search") }
                    OverflowMenu(navigate)
                },
            )
        },
        bottomBar = {
            if (selection.isNotEmpty()) {
                SelectionBar(
                    ref = currentRef,
                    selection = selection,
                    content = loaded[pager.currentPage],
                    translationLabel = current?.shortName ?: "",
                    vm = vm,
                    onNote = { noteFor = selection.min() },
                    onCompare = { compareFor = VerseRef(currentRef.bookId, currentRef.chapter, selection.min()) },
                )
            }
        },
    ) { padding ->
        HorizontalPager(
            state = pager,
            modifier = Modifier.padding(padding).fillMaxSize(),
            key = { it },
        ) { index ->
            ChapterPage(
                vm = vm,
                translationId = settings.translationId,
                index = index,
                jump = jump,
                settings = settings,
                selection = if (index == pager.currentPage) selection else emptySet(),
                onLoaded = { loaded[index] = it },
                onSetup = { navigate(Routes.TRANSLATIONS) },
                onPrev = { vm.goTo(Canon.chapterAt(index - 1).let { VerseRef(it.bookId, it.chapter) }) },
                onNext = { vm.goTo(Canon.chapterAt(index + 1).let { VerseRef(it.bookId, it.chapter) }) },
            )
        }
    }

    noteFor?.let { verse ->
        val notes by remember(currentRef) { vm.notes(currentRef.bookId, currentRef.chapter) }.collectAsState(emptyList())
        NoteDialog(
            title = "${Canon.book(currentRef.bookId).name} ${currentRef.chapter}:$verse",
            initial = notes.firstOrNull { it.verse == verse }?.text.orEmpty(),
            onSave = { vm.saveNote(currentRef, verse, it); noteFor = null },
            onDismiss = { noteFor = null },
        )
    }
    compareFor?.let { ref -> CompareSheet(vm, ref, onDismiss = { compareFor = null }) }
}

@Composable
private fun TranslationMenu(
    current: ReadableTranslation?,
    all: List<ReadableTranslation>,
    onPick: (String) -> Unit,
    onManage: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(current?.shortName ?: "Get a Bible") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            all.forEach { t ->
                DropdownMenuItem(
                    text = { Text("${t.shortName} · ${t.name}" + if (t.isEsv) " (online)" else "") },
                    onClick = { open = false; onPick(t.id) },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(text = { Text("Download translations…") }, onClick = { open = false; onManage() })
        }
    }
}

@Composable
private fun OverflowMenu(navigate: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Bookmarks, highlights & notes") }, onClick = { open = false; navigate(Routes.STUDY) })
            DropdownMenuItem(text = { Text("Translations") }, onClick = { open = false; navigate(Routes.TRANSLATIONS) })
            DropdownMenuItem(text = { Text("Settings") }, onClick = { open = false; navigate(Routes.SETTINGS) })
        }
    }
}

/** Rows of a chapter as the list shows them. */
private sealed interface Line {
    data object Title : Line
    data class Heading(val text: String) : Line
    data class Paragraph(val verses: List<VerseBlock>, val poetry: Boolean) : Line
    data object Footnotes : Line
    data object End : Line
}

private fun layout(content: ChapterContent, showHeadings: Boolean): List<Line> {
    val rows = mutableListOf<Line>(Line.Title)
    var para = mutableListOf<VerseBlock>()
    fun flush() {
        if (para.isNotEmpty()) {
            rows += Line.Paragraph(para, (para.first().segments.firstOrNull()?.poem ?: 0) > 0)
            para = mutableListOf()
        }
    }
    for (v in content.verses) {
        if (v.heading != null || v.paragraph) flush()
        if (v.heading != null && showHeadings) v.heading.split('\n').forEach { rows += Line.Heading(it) }
        para += v
    }
    flush()
    if (content.footnotes.isNotEmpty()) rows += Line.Footnotes
    rows += Line.End
    return rows
}

@Composable
private fun ChapterPage(
    vm: ReaderViewModel,
    translationId: String,
    index: Int,
    jump: Jump,
    settings: Settings,
    selection: Set<Int>,
    onLoaded: (ChapterContent) -> Unit,
    onSetup: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val ref = remember(index) { Canon.chapterAt(index) }
    val reload by vm.reload.collectAsState()
    val result by produceState<ChapterResult?>(null, translationId, index, reload) {
        value = null
        value = vm.load(translationId, index)
    }
    when (val r = result) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is ChapterResult.Failed -> Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(r.message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            if (r.needsSetup) Button(onClick = onSetup) { Text("Open Translations") }
            else OutlinedButton(onClick = vm::retry) { Text("Try again") }
        }
        is ChapterResult.Loaded -> {
            LaunchedEffect(r.content) { onLoaded(r.content) }
            ChapterText(vm, ref, r.content, jump.takeIf { it.index == index }, settings, selection, onPrev, onNext)
        }
    }
}

@Composable
private fun ChapterText(
    vm: ReaderViewModel,
    ref: ChapterRef,
    content: ChapterContent,
    jump: Jump?,
    settings: Settings,
    selection: Set<Int>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val highlights by remember(ref) { vm.highlights(ref.bookId, ref.chapter) }.collectAsState(emptyList())
    val bookmarks by remember(ref) { vm.bookmarks(ref.bookId, ref.chapter) }.collectAsState(emptyList())
    val notes by remember(ref) { vm.notes(ref.bookId, ref.chapter) }.collectAsState(emptyList())
    val rows = remember(content, settings.showHeadings) { layout(content, settings.showHeadings) }
    val listState = rememberLazyListState()
    var flash by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(jump?.id, rows) {
        val verse = jump?.verse ?: return@LaunchedEffect
        val row = rows.indexOfFirst { it is Line.Paragraph && it.verses.any { v -> v.number == verse } }
        if (row >= 0) {
            listState.scrollToItem(row)
            flash = verse
            delay(1600)
            flash = null
        }
    }

    val colors = LocalReaderColors.current
    val scheme = MaterialTheme.colorScheme
    val family = if (settings.serif) FontFamily.Serif else FontFamily.Default
    val body = TextStyle(
        fontFamily = family,
        fontSize = settings.fontSize.sp,
        lineHeight = (settings.fontSize * settings.lineHeight).sp,
        color = scheme.onBackground,
    )
    val hlMap = highlights.associate { it.verse to it.color }
    val marked = bookmarks.map { it.verse }.toSet()
    val noted = notes.map { it.verse }.toSet()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        itemsIndexed(rows) { _, row ->
            val rowModifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 20.dp)
            when (row) {
                Line.Title -> Column(rowModifier.padding(top = 16.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Canon.book(ref.bookId).name, style = MaterialTheme.typography.titleMedium, color = scheme.secondary)
                    Text("${ref.chapter}", fontFamily = family, fontSize = 44.sp, fontWeight = FontWeight.Light, color = scheme.primary)
                }
                is Line.Heading -> Text(
                    row.text,
                    modifier = rowModifier.padding(top = 18.dp, bottom = 4.dp),
                    style = body.copy(fontSize = (settings.fontSize - 1).sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default),
                )
                is Line.Paragraph -> Text(
                    text = paragraphText(row, settings, selection, flash, hlMap, marked, noted, colors.highlights, colors.redLetter, scheme.primary, vm::toggle),
                    modifier = rowModifier.padding(vertical = 4.dp),
                    style = body,
                )
                Line.Footnotes -> Column(rowModifier.padding(top = 20.dp)) {
                    HorizontalDivider()
                    Text("Notes", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 8.dp))
                    content.footnotes.forEach { f ->
                        Text("${ref.chapter}:${f.verse}  ${f.text}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 4.dp))
                    }
                }
                Line.End -> Column(rowModifier.padding(top = 24.dp, bottom = 48.dp)) {
                    content.attribution?.let { Attribution(it) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val index = Canon.globalIndex(ref)
                        if (index > 0) TextButton(onClick = onPrev) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null); Text("Previous")
                        } else Spacer(Modifier)
                        if (index < Canon.totalChapters - 1) TextButton(onClick = onNext) {
                            Text("Next"); Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Attribution(text: String) {
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = buildAnnotatedString {
        val i = text.indexOf("www.esv.org")
        if (i < 0) append(text) else {
            append(text.substring(0, i))
            withLink(LinkAnnotation.Url("https://www.esv.org", TextLinkStyles(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)))) {
                append("www.esv.org")
            }
            append(text.substring(i + "www.esv.org".length))
        }
    }
    Text(annotated, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 16.dp))
}

/** One displayed line: a prose paragraph or a poetry line, holding parts of one or more verses. */
private class TextLine(val poem: Int) {
    val parts = mutableListOf<Pair<VerseBlock, MutableList<Segment>>>()
}

/** Splits a paragraph's verses into prose paragraphs and poetry lines. */
private fun toLines(row: Line.Paragraph): List<TextLine> {
    val lines = mutableListOf<TextLine>()
    for (v in row.verses) {
        v.segments.forEach { seg ->
            if (lines.isEmpty() || (seg.breakBefore && !seg.noteMarker)) {
                lines += TextLine(seg.poem)
            }
            val line = lines.last()
            val last = line.parts.lastOrNull()
            if (last != null && last.first === v) last.second += seg else line.parts += v to mutableListOf(seg)
        }
    }
    return lines
}

private val noSpaceBefore = setOf('”', '’', ',', '.', ';', ':', '!', '?', ')', ']', '—')

private fun paragraphText(
    row: Line.Paragraph,
    settings: Settings,
    selection: Set<Int>,
    flash: Int?,
    highlights: Map<Int, Int>,
    bookmarks: Set<Int>,
    notes: Set<Int>,
    highlightColors: List<Color>,
    redLetter: Color,
    accent: Color,
    onTap: (Int) -> Unit,
): AnnotatedString = buildAnnotatedString {
    val numbered = mutableSetOf<Int>()
    val lines = toLines(row)
    val lastPartOf = lines.flatMap { it.parts }.groupBy { it.first.number }.mapValues { it.value.last() }
    lines.forEach { line ->
        val indent = when {
            line.poem >= 2 -> TextIndent(firstLine = 2.5.em, restLine = 3.5.em)
            line.poem == 1 -> TextIndent(firstLine = 0.5.em, restLine = 2.5.em)
            else -> TextIndent(firstLine = 1.2.em) // every prose line here starts a paragraph
        }
        withStyle(ParagraphStyle(textIndent = indent)) {
            var needSpace = false
            line.parts.forEach { part ->
                val (v, segs) = part
                val bg = when {
                    v.number in selection -> accent.copy(alpha = 0.18f)
                    v.number == flash -> accent.copy(alpha = 0.28f)
                    else -> highlights[v.number]?.let { highlightColors.getOrNull(it) } ?: Color.Unspecified
                }
                val style = SpanStyle(
                    background = bg,
                    textDecoration = if (v.number in selection) TextDecoration.Underline else null,
                )
                if (needSpace && segs.firstOrNull()?.noteMarker != true) append(" ")
                withLink(LinkAnnotation.Clickable("v${v.number}") { onTap(v.number) }) {
                    withStyle(style) {
                        if (numbered.add(v.number)) {
                            if (v.number > 0 && settings.showVerseNumbers) {
                                withStyle(SpanStyle(fontSize = 0.62.em, baselineShift = BaselineShift.Superscript, color = accent, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Default)) {
                                    if (v.number in bookmarks) append("★")
                                    append(v.number.toString())
                                }
                                append("\u00A0")
                            } else if (v.number in bookmarks) {
                                withStyle(SpanStyle(color = accent)) { append("★ ") }
                            }
                        }
                        var first = true
                        for (seg in segs) {
                            if (seg.noteMarker) {
                                withStyle(SpanStyle(fontSize = 0.6.em, baselineShift = BaselineShift.Superscript, color = accent)) { append("†") }
                                first = false
                                continue
                            }
                            val text = seg.text.trim()
                            if (text.isEmpty()) continue
                            if (!first && text.first() !in noSpaceBefore) append(" ")
                            if (seg.jesus && settings.redLetters) withStyle(SpanStyle(color = redLetter)) { append(text) }
                            else append(text)
                            first = false
                        }
                        if (v.number in notes && lastPartOf[v.number] === part) {
                            withStyle(SpanStyle(color = accent, fontStyle = FontStyle.Normal)) { append(" ✎") }
                        }
                    }
                }
                needSpace = true
            }
        }
    }
}

private fun verseLabel(ref: ChapterRef, verses: Set<Int>): String {
    val sorted = verses.sorted()
    val ranges = mutableListOf<String>()
    var start = sorted.first(); var prev = start
    for (v in sorted.drop(1) + listOf(Int.MIN_VALUE)) {
        if (v == prev + 1) { prev = v; continue }
        ranges += if (start == prev) "$start" else "$start–$prev"
        start = v; prev = v
    }
    return "${Canon.book(ref.bookId).name} ${ref.chapter}:${ranges.joinToString(", ")}"
}

@Composable
private fun SelectionBar(
    ref: ChapterRef,
    selection: Set<Int>,
    content: ChapterContent?,
    translationLabel: String,
    vm: ReaderViewModel,
    onNote: () -> Unit,
    onCompare: () -> Unit,
) {
    val colors = LocalReaderColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val bookmarks by remember(ref) { vm.bookmarks(ref.bookId, ref.chapter) }.collectAsState(emptyList())
    val allBookmarked = selection.all { v -> bookmarks.any { it.verse == v } }
    val label = verseLabel(ref, selection)
    fun shareText(): String {
        val verses = content?.verses?.filter { it.number in selection }.orEmpty()
        val body = verses.joinToString(" ") { "${it.number} ${it.plainText}" }
        val tag = if (content?.translationId == ESV_ID) "ESV" else translationLabel
        return "$label ($tag)\n$body"
    }
    Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = vm::clearSelection) { Icon(Icons.Default.Close, "Clear selection") }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                colors.highlights.forEachIndexed { i, c ->
                    Box(
                        Modifier.padding(4.dp).size(30.dp).background(c.copy(alpha = 1f), CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable(onClickLabel = "Highlight ${HighlightNames[i]}") { vm.highlight(ref, i) }
                    )
                }
                TextButton(onClick = { vm.highlight(ref, null) }) { Text("Clear") }
                IconButton(onClick = { vm.bookmark(ref, !allBookmarked) }) {
                    Icon(if (allBookmarked) Icons.Filled.Star else Icons.Outlined.Star, if (allBookmarked) "Remove bookmark" else "Bookmark")
                }
                IconButton(onClick = onNote) { Icon(Icons.Default.Edit, "Note") }
                TextButton(onClick = { clipboard.setText(AnnotatedString(shareText())); vm.clearSelection() }) { Text("Copy") }
                IconButton(onClick = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText())
                    context.startActivity(Intent.createChooser(send, "Share verses"))
                    vm.clearSelection()
                }) { Icon(Icons.Default.Share, "Share") }
                IconButton(onClick = onCompare) { Icon(Icons.AutoMirrored.Filled.List, "Compare translations") }
            }
        }
    }
}

@Composable
private fun NoteDialog(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Note on $title") },
        text = {
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().height(180.dp), placeholder = { Text("Write your note…") })
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = {
            Row {
                if (initial.isNotEmpty()) TextButton(onClick = { onSave("") }) { Text("Delete") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompareSheet(vm: ReaderViewModel, ref: VerseRef, onDismiss: () -> Unit) {
    val rows by produceState<List<Pair<ReadableTranslation, String?>>?>(null, ref) { value = vm.compare(ref) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
            Text(ref.display(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 12.dp))
            val list = rows
            if (list == null) CircularProgressIndicator()
            else list.forEach { (t, text) ->
                Text(t.shortName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                    text ?: if (t.isEsv) "Not available offline (needs your ESV key and a connection)." else "Not in this translation.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
    }
}
