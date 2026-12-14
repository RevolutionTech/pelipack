package com.revolutiontech.pelipack.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.data.transfer.TransferSummary
import com.revolutiontech.pelipack.core.designsystem.theme.PelipackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val idle = SettingsUiState(versionName = "0.6.0", exportFileName = "pelipack-2026-12-14.json")
    private val summary = TransferSummary(activeLists = 4, archivedLists = 2, templates = 5)
    private val clicks = mutableListOf<String>()

    private fun show(uiState: SettingsUiState, darkTheme: Boolean = false) {
        composeRule.setContent {
            PelipackTheme(darkTheme = darkTheme) {
                SettingsScreen(
                    uiState = uiState,
                    onExport = { clicks += "export" },
                    onImport = { clicks += "import" },
                    onImportAdd = { clicks += "add" },
                    onImportReplace = { clicks += "replace" },
                    onConfirmReplace = { clicks += "confirm" },
                    onDismissDialog = { clicks += "dismiss" },
                )
            }
        }
    }

    @Test
    fun `S1 S10 Settings shows the data rows, headings and the version`() {
        show(idle)

        composeRule.onNode(isHeading() and hasText("Data")).assertIsDisplayed()
        composeRule.onNode(isHeading() and hasText("About")).assertIsDisplayed()
        composeRule.onNodeWithText("Save all lists and templates to a file you choose").assertIsDisplayed()
        composeRule.onNodeWithText("Version 0.6.0").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings.png")

        composeRule.onNode(hasText("Export to file") and hasClickAction(), useUnmergedTree = false).performClick()
        composeRule.onNodeWithText("Import from file").performClick()
        assertThat(clicks).containsExactly("export", "import").inOrder()
    }

    @Test
    @Config(qualifiers = "+night")
    fun `S1 Settings in dark theme`() {
        show(idle, darkTheme = true)

        composeRule.onNodeWithText("Export to file").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings_dark.png")
    }

    @Test
    fun `S8 while working the rows are disabled and progress is announced`() {
        show(idle.copy(isWorking = true))

        composeRule.onNodeWithContentDescription("Working…").assertIsDisplayed()
        composeRule.onNodeWithText("Export to file").performClick()
        assertThat(clicks).isEmpty()
    }

    @Test
    fun `S3 the import dialog shows what's in the file and offers Add and Replace`() {
        show(idle.copy(dialog = SettingsDialog.ChooseImport(summary)))

        composeRule.onNodeWithText(
            "It has 4 lists, 2 archived lists and 5 templates.",
            substring = true,
        ).assertIsDisplayed()
        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/settings_import_dialog.png")

        composeRule.onNodeWithText("Add to my data").performClick()
        composeRule.onNodeWithText("Replace my data").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        assertThat(clicks).containsExactly("add", "replace", "dismiss").inOrder()
    }

    @Test
    fun `S3 a file without archived lists leaves them out of the summary`() {
        show(idle.copy(dialog = SettingsDialog.ChooseImport(TransferSummary(1, 0, 1))))

        composeRule.onNodeWithText("It has 1 list and 1 template.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `S5 Replace asks for confirmation with the file's counts`() {
        show(idle.copy(dialog = SettingsDialog.ConfirmReplace(summary)))

        composeRule.onNodeWithText("Replace all lists and templates?").assertIsDisplayed()
        composeRule.onNodeWithText("6 lists and 5 templates", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Replace").performClick()
        assertThat(clicks).containsExactly("confirm")
    }

    @Test
    fun `S6 errors say why the file can't be imported`() {
        show(idle.copy(dialog = SettingsDialog.Error(SettingsError.NewerVersion)))

        composeRule.onNodeWithText("Can't import this file").assertIsDisplayed()
        composeRule.onNodeWithText("newer version of Pelipack", substring = true).assertIsDisplayed()
        composeRule.onNode(isDialog()).captureRoboImage("src/test/screenshots/settings_error.png")
        composeRule.onNodeWithText("OK").performClick()
        assertThat(clicks).containsExactly("dismiss")
    }
}
