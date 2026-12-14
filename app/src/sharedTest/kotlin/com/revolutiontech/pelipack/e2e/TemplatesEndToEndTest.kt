package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import com.revolutiontech.pelipack.e2e.PelipackRobot.Companion.isHeading
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Product spec §4.3: templates, their order, and their independence from lists. */
@HiltAndroidTest
class TemplatesEndToEndTest : EndToEndTest() {
    @Test
    fun t9_t1_seededTemplatesAppearInOrder() {
        robot.openTab("Templates")

        robot.eventually("seeded templates in order") {
            robot.templateOrder() == listOf("Essentials", "Work", "International")
        }
        robot.waitForText("7 items")
    }

    @Test
    fun t2_n6_reorderingTemplatesChangesNewListOrder() {
        robot.openTab("Templates")
        robot.waitForText("International")

        robot.moveTemplate("International", "Move to top")
        robot.eventually("International moved to top") {
            robot.templateOrder() == listOf("International", "Essentials", "Work")
        }

        robot.openTab("Lists")
        robot.openNewListSheet()
        robot.eventually("the sheet follows template order") {
            robot.sheetTemplateOrder() == listOf("International", "Essentials", "Work")
        }
    }

    @Test
    fun t3_newTemplateCanBeUsedForANewList() {
        robot.openTab("Templates")
        robot.waitForText("Essentials")
        robot.createTemplate("Camping", listOf("Tent", "Sleeping bag"))
        robot.waitForText("2 items")

        robot.openTab("Lists")
        robot.createList("Camping")

        robot.waitFor(isHeading() and hasText("Camping"))
        robot.eventuallyUnchecked("Tent", "Sleeping bag")
    }

    @Test
    fun scenario8_editingATemplateDoesNotChangeExistingLists() {
        robot.createList("Work")
        robot.eventually("list created") { "Pen" in robot.checklist().unchecked }
        robot.back()

        robot.openTab("Templates")
        robot.openCard("Work")
        robot.eventually("template items shown") { "Pen" in robot.templateItems() }
        robot.renameItem("Pen", "Fountain pen")
        robot.back()

        robot.openTab("Lists")
        robot.openCard("Work")
        robot.eventually("the list still has Pen") { "Pen" in robot.checklist().unchecked }
    }

    @Test
    fun t5_deletingATemplateAsksForConfirmation() {
        robot.openTab("Templates")
        robot.openCard("Work")

        robot.menu("Delete")
        robot.waitForText("Delete this template?")
        robot.tapButton("Delete")

        robot.eventually("Work is gone") { robot.templateOrder() == listOf("Essentials", "International") }
        robot.waitFor(hasText("Essentials") and hasClickAction())
    }
}
