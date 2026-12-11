package com.offlinebible.app.ui.translations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.offlinebible.app.AppContainer
import com.offlinebible.app.InstallState
import android.content.Context
import android.text.format.Formatter
import com.offlinebible.app.data.ESV_ID
import com.offlinebible.app.data.StorageEstimate
import com.offlinebible.app.data.db.TranslationEntity
import com.offlinebible.app.data.esv.EsvCachePolicy
import com.offlinebible.app.data.remote.Catalog
import com.offlinebible.app.data.remote.CatalogTranslation
import com.offlinebible.app.ui.BackTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Translations worth suggesting first; all others are still listed below them. */
private val featured = listOf("BSB", "ENGWEBP", "eng_kjv", "eng_net", "eng_lsv", "eng_asv", "eng_leb")

@Composable
fun TranslationsScreen(container: AppContainer, onBack: () -> Unit) {
    val installed by container.bible.installed.collectAsState(emptyList())
    val installs by container.installs.collectAsState()
    val settings by container.settings.settings.collectAsState()
    var catalog by remember { mutableStateOf<List<CatalogTranslation>?>(null) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }
    var filter by rememberSaveable { mutableStateOf("") }
    var allLanguages by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<TranslationEntity?>(null) }
    val deleting by container.deleting.collectAsState()
    val context = LocalContext.current
    // Re-read free space whenever the set of installed translations or deletions changes.
    val freeBytes = remember(installed, deleting, installs) { container.freeBytes() }

    LaunchedEffect(attempt) {
        catalogError = null
        try {
            catalog = withContext(Dispatchers.IO) { Catalog.fetch() }
        } catch (e: Exception) {
            catalogError = "Couldn't load the list of translations. Check your connection."
        }
    }

    val installedIds = installed.map { it.id }.toSet()
    val shown = catalog.orEmpty()
        .filter { it.id !in installedIds && it.numberOfBooks > 0 }
        .filter { allLanguages || it.language == "eng" }
        .filter { filter.isBlank() || listOf(it.name, it.englishName, it.shortName, it.languageName).any { s -> s.contains(filter, ignoreCase = true) } }
        .sortedWith(compareBy({ featured.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.languageName }, { it.englishName }))

    Scaffold(topBar = { BackTopBar("Translations", onBack) }) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                SectionTitle("On this device")
                val used = installed.sumOf { storageOf(it) }
                Text(
                    (if (installed.isNotEmpty()) "Translations use ${formatSize(context, used)}. " else "") +
                        "Free space on your phone: ${formatSize(context, freeBytes)}.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            if (installed.isEmpty()) item {
                Text(
                    "No translations downloaded yet. Pick one below: it's stored on your phone so you can read and search with no connection.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            items(installed, key = { "i-" + it.id }) { t ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${t.shortName} · ${t.name}", style = MaterialTheme.typography.bodyLarge)
                        Text("${t.languageName} · ${"%,d".format(t.verseCount)} verses · ${t.licenseSummary}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            (if (t.storageBytes > 0) "Uses " else "Uses about ") + formatSize(context, storageOf(t)) + " on your phone",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (t.id in deleting) {
                        CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                    } else {
                        if (settings.translationId == t.id) Icon(Icons.Default.Check, "Reading now", tint = MaterialTheme.colorScheme.primary)
                        else TextButton(onClick = { container.settings.update { it.copy(translationId = t.id) } }) { Text("Read") }
                        IconButton(onClick = { confirmDelete = t }) { Icon(Icons.Default.Delete, "Delete ${t.shortName}") }
                    }
                }
            }

            item { SectionTitle("ESV (English Standard Version)") }
            item { EsvCard(container) }

            item { SectionTitle("Download") }
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    OutlinedTextField(filter, { filter = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Filter by name or language") })
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !allLanguages, onClick = { allLanguages = false }, label = { Text("English") })
                        FilterChip(selected = allLanguages, onClick = { allLanguages = true }, label = { Text("All languages") })
                    }
                    Text(
                        "Free and public-domain texts from bible.helloao.org (Free Use Bible API).",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            when {
                catalogError != null -> item {
                    Column(Modifier.padding(16.dp)) {
                        Text(catalogError!!)
                        OutlinedButton(onClick = { attempt++ }, modifier = Modifier.padding(top = 8.dp)) { Text("Try again") }
                    }
                }
                catalog == null -> item { CircularProgressIndicator(Modifier.padding(24.dp)) }
                else -> items(shown, key = { "c-" + it.id }) { t ->
                    CatalogRow(t, installs[t.id], size = { container.downloadSize(t) }, freeBytes = freeBytes, onInstall = { container.install(t) }, onCancel = { container.cancelInstall(t.id) }, onDismiss = { container.dismissInstallError(t.id) })
                    HorizontalDivider()
                }
            }
        }
    }

    confirmDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete ${t.shortName}?") },
            text = { Text("This frees about ${formatSize(context, storageOf(t))}. Your highlights, bookmarks and notes are kept. You can download it again any time.") },
            confirmButton = { TextButton(onClick = { container.deleteTranslation(t.id); confirmDelete = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }
}

/** Space an installed translation takes: measured at install, or estimated for older installs. */
private fun storageOf(t: TranslationEntity): Long =
    if (t.storageBytes > 0) t.storageBytes else StorageEstimate.fromVerses(t.verseCount)

private fun formatSize(context: Context, bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp))
}

@Composable
private fun CatalogRow(
    t: CatalogTranslation,
    state: InstallState?,
    size: suspend () -> Long?,
    freeBytes: Long,
    onInstall: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // -1 while looking it up; null if the server didn't say (or there's no connection).
    val download by produceState<Long?>(-1L, t.id) { value = size() }
    val needed = download?.takeIf { it >= 0 }?.let { StorageEstimate.fromDownload(it) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${t.shortName} · ${t.englishName}", style = MaterialTheme.typography.bodyLarge)
                val scope = if (t.numberOfBooks >= 66) "Whole Bible" else "${t.numberOfBooks} books"
                Text("${t.languageName} · $scope · ${t.licenseSummary}", style = MaterialTheme.typography.bodySmall)
                Text(
                    when {
                        download == -1L -> "Checking size…"
                        needed == null -> "Size unknown"
                        else -> "${formatSize(context, download!!)} download · about ${formatSize(context, needed)} on your phone"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (needed != null && needed > freeBytes) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                )
                if (needed != null && needed > freeBytes) {
                    Text("Not enough free space", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            when (state) {
                is InstallState.Running -> IconButton(onClick = onCancel) { Icon(Icons.Default.Close, "Cancel download") }
                else -> Button(onClick = onInstall) { Text(if (state is InstallState.Failed) "Retry" else "Download") }
            }
        }
        when (state) {
            is InstallState.Running -> LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            is InstallState.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Dismiss") }
            }
            null -> Unit
        }
    }
}

@Composable
private fun EsvCard(container: AppContainer) {
    val settings by container.settings.settings.collectAsState()
    val cached by container.bible.esvCachedVerses.collectAsState(0)
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var key by remember(settings.esvApiKey) { mutableStateOf(settings.esvApiKey) }
    var reveal by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Crossway doesn't allow the whole ESV to be stored on a device. The app reads it from " +
                    "Crossway's ESV API and keeps up to ${EsvCachePolicy.MAX_VERSES} recently read verses " +
                    "(never more than half of a book) for offline reading, as the API terms require.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.padding(4.dp))
            Text(
                "To use it, create a free API key at api.esv.org (personal, non-commercial use) and paste it here.",
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = { uri.openUri("https://api.esv.org/account/create-application/") }) { Text("Get a key at api.esv.org") }
            OutlinedTextField(
                value = key,
                onValueChange = { key = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("ESV API key") },
                visualTransformation = if (reveal) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = { TextButton(onClick = { reveal = !reveal }) { Text(if (reveal) "Hide" else "Show") } },
            )
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    enabled = key != settings.esvApiKey,
                    onClick = {
                        container.settings.update { it.copy(esvApiKey = key, translationId = if (key.isNotBlank()) ESV_ID else it.translationId) }
                    },
                ) { Text("Save and read ESV") }
                Spacer(Modifier.width(8.dp))
                if (settings.esvApiKey.isNotBlank() && settings.translationId != ESV_ID) {
                    TextButton(onClick = { container.settings.update { it.copy(translationId = ESV_ID) } }) { Text("Read ESV") }
                }
            }
            Text(
                "Stored offline: $cached of ${EsvCachePolicy.MAX_VERSES} verses",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 12.dp),
            )
            LinearProgressIndicator(progress = { cached / EsvCachePolicy.MAX_VERSES.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
            if (cached > 0) TextButton(onClick = { scope.launch { container.bible.clearEsvCache() } }) { Text("Clear stored ESV text") }
        }
    }
}
