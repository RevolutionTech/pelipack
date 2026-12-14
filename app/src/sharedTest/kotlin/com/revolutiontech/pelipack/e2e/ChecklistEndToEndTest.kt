package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import com.revolutiontech.pelipack.e2e.PelipackRobot.Checklist
import com.revolutiontech.pelipack.e2e.PelipackRobot.Companion.isHeading
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Product spec §4.2: the Keep-style checklist editor, driven through the whole app. */
@HiltAndroidTest
class ChecklistEndToEndTest : EndToEndTest() {
    /** A blank list named [title] with [items], typed by hand. */
    private fun startList(title: String, vararg items: String) {
        robot.createList()
        robot.waitFor(isHeading() and isFocused())
        robot.typeInFocusedField(title)
        // A multi-line paste creates one item per line (E-12).
        robot.addItem(items.joinToString("\n"))
        robot.eventuallyUnchecked(*items)
    }

    @Test
    fun scenario2_uncheckedItemReturnsAfterTheItemItFollowed() {
        startList("Trip", "Socks", "Shirt", "Shorts")

        robot.toggle("Shirt")
        robot.eventuallyChecklist(Checklist(unchecked = listOf("Socks", "Shorts"), checked = listOf("Shirt")))
        robot.waitForText("1 checked item")

        // Reorder without dragging, as TalkBack does (E-33).
        robot.moveItem("Shorts", "Move to top")
        robot.eventuallyUnchecked("Shorts", "Socks")

        robot.toggle("Shirt")
        robot.eventuallyChecklist(Checklist(unchecked = listOf("Shorts", "Socks", "Shirt")))
    }

    @Test
    fun scenario3_uncheckAllThenUndoFromTheSnackbar() {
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
        listOf("Laptop", "Notebook", "Pen").forEach(robot::toggle)
        robot.eventually("three items checked") { robot.checklist().checked.size == 3 }

        robot.menu("Uncheck all items")
        robot.eventuallyChecklist(
            Checklist(
                listOf("Laptop", "Laptop charger", "Work badge", "Notebook", "Pen", "Headphones", "Business attire"),
            ),
        )
        robot.waitForText("Unchecked 3 items")

        robot.tapButton("Undo")
        robot.eventuallyChecklist(
            Checklist(
                unchecked = listOf("Laptop charger", "Work badge", "Headphones", "Business attire"),
                checked = listOf("Laptop", "Notebook", "Pen"),
            ),
        )
    }

    @Test
    fun scenario4_undoRevertsStepByStepAndRedoReplays() {
        startList("Beach", "Towel", "Hat")

        robot.toggle("Towel")
        robot.addItem("Sunscreen")
        robot.moveItem("Hat", "Move to bottom")
        val afterAll = Checklist(unchecked = listOf("Sunscreen", "Hat"), checked = listOf("Towel"))
        robot.eventuallyChecklist(afterAll)

        robot.undo()
        robot.eventuallyChecklist(Checklist(unchecked = listOf("Hat", "Sunscreen"), checked = listOf("Towel")))
        robot.undo()
        robot.eventuallyChecklist(Checklist(unchecked = listOf("Hat"), checked = listOf("Towel")))
        robot.undo()
        robot.eventuallyChecklist(Checklist(unchecked = listOf("Towel", "Hat")))

        repeat(3) { robot.redo() }
        robot.eventuallyChecklist(afterAll)
    }

    @Test
    fun e11_enterAtTheEndOfAnItemStartsANewOneBelow() {
        startList("Trip", "Socks", "Shorts")
        robot.focusItem("Socks")

        robot.typeInFocusedField("\n")
        robot.typeInFocusedField("Shirt")

        robot.eventuallyUnchecked("Socks", "Shirt", "Shorts")
    }

    @Test
    fun e11_enterAtTheStartOfTheFirstItemOpensAnItemAbove() {
        startList("Trip", "Socks", "Shorts")
        robot.focusItemAtStart("Socks")

        robot.typeInFocusedField("\n")
        robot.eventuallyUnchecked("List item", "Socks", "Shorts")

        robot.focusEmptyItem()
        robot.typeInFocusedField("Passport")
        robot.eventuallyUnchecked("Passport", "Socks", "Shorts")
    }

    @Test
    fun e22_e13_leavingTheEditorKeepsTypedTextAndDropsBlankItems() {
        startList("Trip", "Socks")
        robot.addItem("Passport")
        robot.addItem("")

        robot.back()
        robot.openCard("Trip")

        robot.eventuallyUnchecked("Socks", "Passport")
    }

    @Test
    fun e50_deletedItemComesBackWithUndo() {
        startList("Trip", "Socks", "Shirt", "Shorts")
        robot.focusItem("Shirt")
        robot.tapIcon("Delete item")
        robot.eventuallyUnchecked("Socks", "Shorts")

        robot.tapButton("Undo")

        robot.eventuallyUnchecked("Socks", "Shirt", "Shorts")
    }

    @Test
    fun l2_l3_listCardShowsProgressAndPackedState() {
        startList("Trip", "Socks", "Shirt")
        robot.toggle("Socks")
        robot.toggle("Shirt")
        robot.back()

        robot.waitForText("2 of 2 done")
        robot.waitFor(hasText("Trip") and hasClickAction())
        robot.waitFor(hasContentDescription("Packed"))
    }
}
