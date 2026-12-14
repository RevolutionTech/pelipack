package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.revolutiontech.pelipack.e2e.PelipackRobot.Companion.isToggleable
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Product spec §4.5 and scenario 6: archiving and the Archive screen. */
@HiltAndroidTest
class ArchiveEndToEndTest : EndToEndTest() {
    @Test
    fun scenario6_archiveRoundTrip() {
        robot.createList("Work")
        robot.waitForText("Laptop")

        // E-43: archiving from the editor goes back to Lists and offers Undo there.
        robot.menu("Archive")
        robot.waitForText("List archived")
        robot.waitForText("No packing lists yet")

        // A-2: archived lists open read-only.
        robot.openTab("Archive")
        robot.openCard("Work")
        robot.waitForText("This list is archived")
        composeRule.onNode(hasContentDescription("Laptop") and isToggleable()).assertIsNotEnabled()
        robot.waitUntilGone(hasContentDescription("Undo"))

        robot.tapButton("Unarchive")
        robot.waitUntilGone(hasText("This list is archived"))
        robot.back()
        robot.waitForText("Archived lists appear here")

        robot.openTab("Lists")
        robot.waitFor(hasText("Work") and hasClickAction())
    }

    @Test
    fun l8_archiveFromSelectionCanBeUndone() {
        robot.createList("Work")
        robot.back()

        robot.longPressCard("Work")
        robot.tapIcon("Archive")
        robot.waitForText("No packing lists yet")

        robot.tapButton("Undo")
        robot.waitFor(hasText("Work") and hasClickAction())
    }

    @Test
    fun a4_deletePermanentlyAsksForConfirmation() {
        robot.createList("Work")
        robot.menu("Archive")
        robot.openTab("Archive")

        robot.longPressCard("Work")
        robot.tapIcon("Delete permanently")
        robot.waitForText("Delete 1 list permanently?")
        robot.tapButton("Delete permanently")

        robot.waitForText("Archived lists appear here")
    }
}
