package com.offlinebible.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.offlinebible.app.data.TranslationInstaller
import com.offlinebible.app.data.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Screenshots of the real app screens, saved to app/build/outputs/roborazzi. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    companion object {
        private val server = TestServer()
        @JvmStatic @AfterClass fun stop() = server.close()
    }

    init {
        val app = ApplicationProvider.getApplicationContext<BibleApp>()
        runBlocking { TranslationInstaller(app.container.db).install(server.translation) {} }
        app.container.settings.update { it.copy(translationId = "BSB", theme = ThemeMode.Light) }
        app.container.settings.visit("JHN", 3)
    }

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String) = rule.waitUntil(5_000) {
        rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun readerJohn3() {
        waitForText("Nicodemus")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/reader_john3.png")
    }

    @Test fun pickerThenPsalm23Dark() {
        rule.onNodeWithText("John 3").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/picker.png")
        rule.onNodeWithText("Book or reference").performTextInput("ps 23")
        rule.onNodeWithText("Open Psalms 23").performClick()
        val app = ApplicationProvider.getApplicationContext<BibleApp>()
        app.container.settings.update { it.copy(theme = ThemeMode.Dark) }
        waitForText("The LORD is my shepherd")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/reader_psalm23_dark.png")
    }

    @Test fun search() {
        rule.onNodeWithContentDescription("Search").performClick()
        rule.onNodeWithText("Words, or", substring = true).performTextInput("world")
        waitForText("verses")
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/search.png")
    }

    @Test fun translations() {
        rule.onNodeWithText("BSB").performClick()
        rule.onNodeWithText("Download translations…").performClick()
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/translations.png")
    }
}
