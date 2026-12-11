package com.offlinebible.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.offlinebible.app.AppContainer
import com.offlinebible.app.ui.picker.PickerScreen
import com.offlinebible.app.ui.reader.ReaderScreen
import com.offlinebible.app.ui.reader.ReaderViewModel
import com.offlinebible.app.ui.search.SearchScreen
import com.offlinebible.app.ui.settings.SettingsScreen
import com.offlinebible.app.ui.study.StudyScreen
import com.offlinebible.app.ui.translations.TranslationsScreen

object Routes {
    const val READER = "reader"
    const val PICKER = "picker"
    const val SEARCH = "search"
    const val TRANSLATIONS = "translations"
    const val STUDY = "study"
    const val SETTINGS = "settings"
}

@Composable
fun AppNavigation(container: AppContainer, reader: ReaderViewModel) {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    val openInReader: (com.offlinebible.app.data.VerseRef) -> Unit = { ref ->
        reader.goTo(ref)
        nav.popBackStack(Routes.READER, inclusive = false)
    }
    NavHost(nav, startDestination = Routes.READER) {
        composable(Routes.READER) { ReaderScreen(reader, navigate = { nav.navigate(it) }) }
        composable(Routes.PICKER) { PickerScreen(container, onOpen = openInReader, onBack = back) }
        composable(Routes.SEARCH) { SearchScreen(container, onOpen = openInReader, onBack = back) }
        composable(Routes.TRANSLATIONS) { TranslationsScreen(container, onBack = back) }
        composable(Routes.STUDY) { StudyScreen(container, onOpen = openInReader, onBack = back) }
        composable(Routes.SETTINGS) { SettingsScreen(container, onBack = back) }
    }
}
