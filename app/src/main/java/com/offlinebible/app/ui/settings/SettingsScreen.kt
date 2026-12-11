package com.offlinebible.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlinebible.app.AppContainer
import com.offlinebible.app.data.ESV_ATTRIBUTION
import com.offlinebible.app.data.Settings
import com.offlinebible.app.data.ThemeMode
import com.offlinebible.app.ui.BackTopBar
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val s by container.settings.settings.collectAsState()
    val update: ((Settings) -> Settings) -> Unit = container.settings::update
    Scaffold(topBar = { BackTopBar("Settings", onBack) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Reading", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "In the beginning was the Word, and the Word was with God.",
                fontFamily = if (s.serif) FontFamily.Serif else FontFamily.Default,
                fontSize = s.fontSize.sp,
                lineHeight = (s.fontSize * s.lineHeight).sp,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            Text("Text size: ${s.fontSize}")
            Slider(value = s.fontSize.toFloat(), onValueChange = { v -> update { it.copy(fontSize = v.roundToInt()) } }, valueRange = 13f..32f, steps = 18)
            Text("Line spacing: ${"%.2f".format(s.lineHeight)}")
            Slider(value = s.lineHeight, onValueChange = { v -> update { it.copy(lineHeight = (v * 20).roundToInt() / 20f) } }, valueRange = 1.2f..2.2f)
            Text("Theme", modifier = Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { m -> FilterChip(selected = s.theme == m, onClick = { update { it.copy(theme = m) } }, label = { Text(m.name) }) }
            }
            Toggle("Serif font", s.serif) { v -> update { it.copy(serif = v) } }
            Toggle("Words of Jesus in red", s.redLetters) { v -> update { it.copy(redLetters = v) } }
            Toggle("Verse numbers", s.showVerseNumbers) { v -> update { it.copy(showVerseNumbers = v) } }
            Toggle("Section headings", s.showHeadings) { v -> update { it.copy(showHeadings = v) } }
            Toggle("Keep screen on while reading", s.keepScreenOn) { v -> update { it.copy(keepScreenOn = v) } }

            HorizontalDivider(Modifier.padding(vertical = 16.dp))
            Text("About the texts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                "Downloadable translations come from the Free Use Bible API (bible.helloao.org). Each one's license is shown in Translations.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp),
            )
            Text(ESV_ATTRIBUTION, style = MaterialTheme.typography.bodySmall)
            Text(
                "ESV text is provided through the ESV API under Crossway's terms: non-commercial use, at most 500 verses stored on the device, and an API key that belongs to you.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
