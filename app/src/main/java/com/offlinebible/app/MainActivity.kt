package com.offlinebible.app

import android.os.Bundle
import android.view.WindowManager
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.offlinebible.app.ui.AppNavigation
import com.offlinebible.app.ui.reader.ReaderViewModel
import com.offlinebible.app.ui.theme.BibleTheme
import com.offlinebible.app.ui.theme.LocalReaderColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as BibleApp).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            BibleTheme(settings.theme) {
                // Status and navigation bar icons follow the app's theme, not the system's, so
                // they stay visible when the app is set to Dark on a light phone (or the reverse).
                val dark = LocalReaderColors.current.isDark
                LaunchedEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
                val reader: ReaderViewModel = viewModel(factory = ReaderViewModel.factory(container))
                AppNavigation(container, reader)
            }
        }
    }
}
