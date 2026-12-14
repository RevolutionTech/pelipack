package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import com.revolutiontech.pelipack.e2e.PelipackRobot.Companion.isHeading
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Product spec §4.7: to-do items. */
@HiltAndroidTest
class TodosEndToEndTest : EndToEndTest() {
    @Test
    fun td4_makingAnItemAToDoMovesItToTheTopAndUndoPutsItBack() {
        robot.createList("Work")
        robot.eventuallyUnchecked(
            "Laptop",
            "Laptop charger",
            "Work badge",
            "Notebook",
            "Pen",
            "Headphones",
            "Business attire",
        )
        robot.waitUntilGone(hasText("To do"))

        robot.makeTodo("Notebook")

        robot.waitFor(isHeading() and hasText("To do"))
        robot.eventuallyTodos("Notebook")
        robot.eventuallyUnchecked("Laptop", "Laptop charger", "Work badge", "Pen", "Headphones", "Business attire")

        robot.undo()
        robot.eventuallyTodos()
        robot.eventuallyUnchecked(
            "Laptop",
            "Laptop charger",
            "Work badge",
            "Notebook",
            "Pen",
            "Headphones",
            "Business attire",
        )
        robot.waitUntilGone(hasText("To do"))
    }

    @Test
    fun td3_td5_addedToDosAndEnterStayInTheToDoSection() {
        robot.createList("Work")

        robot.addTodo("Charge laptop")
        robot.eventuallyTodos("Charge laptop")
        robot.typeInFocusedField("\nPrint tickets")
        robot.eventuallyTodos("Charge laptop", "Print tickets")

        robot.addTodo("Water plants", fromSection = true)
        robot.eventuallyTodos("Charge laptop", "Print tickets", "Water plants")
        robot.makePackingItem("Print tickets")
        robot.eventuallyTodos("Charge laptop", "Water plants")
        robot.eventually("Print tickets heads the packing items") {
            robot.checklist().unchecked.firstOrNull() == "Print tickets"
        }
    }

    @Test
    fun td11_cardsCountToDosWithPackingItemsAndPreviewThemFirst() {
        robot.createList("International")
        robot.eventuallyTodos("Check passport expiry", "Tell your bank you're travelling")

        robot.toggle("Check passport expiry")
        robot.toggle("Passport")
        robot.eventually("both are checked, to-do first") {
            robot.checklist().checked == listOf("Check passport expiry", "Passport")
        }

        robot.back()
        robot.waitForText("2 of 8 done")
        // The card previews open items in list order: the open to-do before the packing items.
        robot.waitForText("Tell your bank you're travelling")
    }

    @Test
    fun td9_listsAreOrderedByTypeAndMergedPerType() {
        robot.openTab("Templates")
        robot.waitForText("International")
        robot.createTemplate("Errands", listOf("Passport", "Snacks"))
        robot.openCard("Errands")
        robot.makeTodo("Passport")
        robot.eventually("Passport is the template's first item") {
            robot.templateItems().firstOrNull() == "Passport"
        }
        robot.back()
        robot.openTab("Lists")

        robot.openNewListSheet("Errands", "International")
        composeRule.onNodeWithText("7 items and 3 to-dos from 2 templates").assertIsDisplayed()
        robot.tapButton("Create")

        // To-dos first, then template order; a "Passport" to-do is not a duplicate of the packing item (D-14).
        robot.waitFor(isHeading() and hasText("International + Errands"))
        robot.eventuallyTodos("Check passport expiry", "Tell your bank you're travelling", "Passport")
        val packing = listOf(
            "Passport",
            "Visa documents",
            "Travel adapter",
            "Foreign currency",
            "Travel insurance details",
            "Copies of documents",
            "Snacks",
        )
        robot.eventually("Expected packing items $packing") { robot.allUnchecked() == packing }
        robot.back()
        robot.waitFor(hasText("International + Errands") and hasClickAction())
        robot.waitForText("0 of 10 done")
    }
}
