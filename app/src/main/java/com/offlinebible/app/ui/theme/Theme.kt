package com.offlinebible.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.offlinebible.app.data.ThemeMode

private val Light = lightColorScheme(
    primary = Color(0xFF6B4E16), onPrimary = Color.White,
    primaryContainer = Color(0xFFF6DFB4), onPrimaryContainer = Color(0xFF241A00),
    secondary = Color(0xFF6A5D44), background = Color(0xFFFFFBF6), surface = Color(0xFFFFFBF6),
    surfaceVariant = Color(0xFFEFE6D8), secondaryContainer = Color(0xFFF2E1C1), onSecondaryContainer = Color(0xFF241A04),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFBF3E8), surfaceContainer = Color(0xFFF6EEE2),
    surfaceContainerHigh = Color(0xFFF1E8DB), surfaceContainerHighest = Color(0xFFEBE2D4),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFE5C17D), onPrimary = Color(0xFF3C2C00),
    primaryContainer = Color(0xFF543F0A), onPrimaryContainer = Color(0xFFF6DFB4),
    secondary = Color(0xFFD6C4A4), background = Color(0xFF15130F), surface = Color(0xFF15130F),
    surfaceVariant = Color(0xFF2B2720), secondaryContainer = Color(0xFF4F4430), onSecondaryContainer = Color(0xFFF3E0BF),
    surfaceContainerLowest = Color(0xFF0F0D0A), surfaceContainerLow = Color(0xFF1D1A16), surfaceContainer = Color(0xFF221F1A),
    surfaceContainerHigh = Color(0xFF2C2924), surfaceContainerHighest = Color(0xFF37332E),
)
private val Sepia = lightColorScheme(
    primary = Color(0xFF7A4F1D), onPrimary = Color.White,
    primaryContainer = Color(0xFFE9D2AE), onPrimaryContainer = Color(0xFF2B1A05),
    secondary = Color(0xFF6E5B43), background = Color(0xFFF4E9D4), surface = Color(0xFFF4E9D4),
    onBackground = Color(0xFF3B2F22), onSurface = Color(0xFF3B2F22), surfaceVariant = Color(0xFFE8D9BD),
    secondaryContainer = Color(0xFFE6CFA6), onSecondaryContainer = Color(0xFF2B1A05),
    surfaceContainerLowest = Color(0xFFF9F0DF), surfaceContainerLow = Color(0xFFF0E4CC), surfaceContainer = Color(0xFFECDFC5),
    surfaceContainerHigh = Color(0xFFE7D9BD), surfaceContainerHighest = Color(0xFFE2D3B5),
)

/** Colours for words of Jesus and highlights, tuned per theme. */
data class ReaderColors(val redLetter: Color, val highlights: List<Color>, val isDark: Boolean)

val LocalReaderColors = staticCompositionLocalOf {
    ReaderColors(Color(0xFFB3261E), lightHighlights, false)
}

private val lightHighlights = listOf(Color(0x66FFE066), Color(0x5580D68A), Color(0x5582B4FF), Color(0x55FF9EBB))
private val darkHighlights = listOf(Color(0x55B39A1F), Color(0x55388E4A), Color(0x55385F9E), Color(0x55A3405F))

/** Highlight colour names, in the order of [ReaderColors.highlights]. */
val HighlightNames = listOf("Yellow", "Green", "Blue", "Pink")

@Composable
fun BibleTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Dark -> true
        else -> false
    }
    val scheme = when {
        mode == ThemeMode.Sepia -> Sepia
        dark -> Dark
        else -> Light
    }
    val reader = if (dark) ReaderColors(Color(0xFFFF8A80), darkHighlights, true)
    else ReaderColors(Color(0xFFB3261E), lightHighlights, false)
    androidx.compose.runtime.CompositionLocalProvider(LocalReaderColors provides reader) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
