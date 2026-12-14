package com.revolutiontech.pelipack.e2e

import android.content.Context
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.rule.IntentsRule
import dagger.hilt.android.testing.HiltAndroidTest
import java.io.File
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** Product spec §4.8: export and import as a JSON file, from the Settings tab. */
@HiltAndroidTest
class ImportExportEndToEndTest : EndToEndTest() {
    @get:Rule(order = 3)
    val intents = IntentsRule()

    private val file = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "e2e-export.json")

    @After
    fun deleteFile() {
        file.delete()
    }

    @Test
    fun s7_exportThenReplaceGivesBackTheSameLists() {
        robot.createList("Work")
        robot.toggle("Laptop")
        robot.back()
        robot.exportTo(file)
        robot.waitForText("Exported 1 list and", substring = true)

        robot.openTab("Lists")
        robot.createList("Essentials")
        robot.back()
        robot.eventually("The second list is there") { robot.cardCount("Essentials") == 1 }

        robot.importFrom(file)
        composeRule.onNodeWithText("It has 1 list and", substring = true).assertExists()
        robot.tapButton("Replace my data")
        robot.waitForText("Replace all lists and templates?")
        robot.tapButton("Replace")
        robot.waitForText("Imported 1 list and", substring = true)

        robot.openTab("Lists")
        robot.waitForText("1 of 7 done")
        robot.eventually("Only the exported list is left") {
            robot.cardCount("Work") == 1 &&
                robot.cardCount("Essentials") == 0
        }
    }

    @Test
    fun s4_addKeepsExistingListsAndUndoRemovesTheImport() {
        robot.createList("Work")
        robot.back()
        robot.exportTo(file)

        robot.importFrom(file)
        robot.tapButton("Add to my data")
        robot.waitForText("Imported 1 list and", substring = true)
        robot.openTab("Lists")
        robot.eventually("The list was added next to the existing one") { robot.cardCount("Work") == 2 }

        robot.openTab("Settings")
        composeRule.onNodeWithText("Undo").performClick()
        robot.openTab("Lists")
        robot.eventually("Undo removed only the imported list") { robot.cardCount("Work") == 1 }
    }

    @Test
    fun s6_aFileThatIsNotAnExportChangesNothing() {
        file.writeText("""{"name": "some other app"}""")
        robot.pickForImport(file)

        robot.waitForText("This file isn't a Pelipack export.")
        robot.tapButton("OK")
        robot.waitUntilGone(hasText("Can't import this file"))
    }
}
