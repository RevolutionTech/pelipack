package com.revolutiontech.pelipack.store

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.revolutiontech.pelipack.e2e.EndToEndTest
import dagger.hilt.android.testing.HiltAndroidTest
import java.time.LocalDate
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * Makes the Google Play phone screenshots from the real app: Hilt, the real database, seeded
 * templates, and lists built through the UI. `./gradlew :app:recordRoborazziDebug` writes them to
 * `design/play/screenshots/`; `verifyRoborazziDebug` checks that the files still match the app.
 *
 * The window is 1233 × 2673 px (411 × 891 dp at 3.0 density), a common 19.5:9 phone.
 */
@HiltAndroidTest
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class StoreScreenshotsTest : EndToEndTest() {
    @Test
    fun storeScreenshots() {
        robot.waitForText("No packing lists yet")

        createTemplates()
        capture("04-templates")

        robot.openTab("Lists")
        createCottageList()
        createTorontoList()

        robot.openNewListSheet("Clothes", "Toiletries")
        robot.tapButton("Add trip dates")
        robot.pickTripDates(TRIP_START, TRIP_END)
        robot.waitForText("3 days", substring = true)
        composeRule.onNode(hasText("List name (optional)") and hasSetTextAction())
            .performTextInput("Lisbon long weekend")
        capture("03-new-list")
        robot.tapButton("Create")

        robot.waitFor(hasContentDescription("More options"))
        robot.addTodo("Check passport expiry")
        robot.addTodo("Book airport transfer", fromSection = true)
        robot.eventuallyTodos("Check passport expiry", "Book airport transfer")
        robot.toggle("Check passport expiry")
        robot.toggle("Toothbrush")
        robot.toggle("Toothpaste")
        robot.eventuallyQuantities("Socks" to 3, "Underwear" to 3, "T-shirts" to 3, "Light jacket" to null)

        // Reopen the list so that no item has focus. The checked section is open by default.
        robot.back()
        robot.openCard("Lisbon long weekend")
        robot.waitForText("3 checked items")
        robot.waitForText("Toothbrush")
        capture("02-editor")

        robot.back()
        robot.waitForText("Lisbon long weekend")
        capture("01-lists")
    }

    private fun createTemplates() {
        robot.openTab("Templates")
        robot.waitForText("Essentials")
        robot.createTemplate(
            "Clothes",
            listOf("Socks", "Underwear", "T-shirts", "Light jacket"),
        )
        robot.openCard("Clothes")
        robot.addQuantity("Socks", 7, perDay = true)
        robot.addQuantity("Underwear", 7, perDay = true)
        robot.addQuantity("T-shirts", 4, perDay = true)
        robot.back()
        robot.createTemplate("Toiletries", listOf("Toothbrush", "Toothpaste", "Sunscreen"))
        robot.createTemplate("Beach", listOf("Swimsuit", "Beach towel", "Sunglasses", "Flip-flops"))
        robot.waitForText("Beach")
    }

    private fun createCottageList() {
        robot.createList(name = "Cottage weekend")
        robot.addItem("Firewood\nBoard games\nSwimsuit\nBug spray\nBook")
        robot.eventuallyUnchecked("Firewood", "Board games", "Swimsuit", "Bug spray", "Book")
        robot.toggle("Firewood")
        robot.toggle("Board games")
        robot.back()
        robot.waitForText("Cottage weekend")
    }

    private fun createTorontoList() {
        robot.createList("Work", name = "Toronto work trip")
        robot.toggle("Laptop")
        robot.toggle("Laptop charger")
        robot.toggle("Work badge")
        robot.back()
        robot.waitForText("Toronto work trip")
    }

    private fun capture(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("../design/play/screenshots/$name.png")
    }

    private companion object {
        val TRIP_START: LocalDate = LocalDate.of(2027, 6, 11)
        val TRIP_END: LocalDate = LocalDate.of(2027, 6, 14)
    }
}
