package com.revolutiontech.pelipack.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import com.revolutiontech.pelipack.e2e.PelipackRobot.Companion.isHeading
import dagger.hilt.android.testing.HiltAndroidTest
import java.time.LocalDate
import org.junit.Test

/** Product spec §4.6: item quantities and trip dates. */
@HiltAndroidTest
class QuantitiesEndToEndTest : EndToEndTest() {
    private val friday = LocalDate.of(2027, 6, 11)
    private val sunday = LocalDate.of(2027, 6, 13)

    @Test
    fun q7_perDayQuantitiesFollowTheTripDates() {
        // Seeded: Essentials' "Change of clothes" is 1 per day, up to 7 (Q-13).
        robot.openNewListSheet("Essentials")
        robot.tapButton("Add trip dates")
        robot.pickTripDates(friday, sunday)
        robot.waitForText("2 days", substring = true)
        robot.tapButton("Create")

        robot.waitFor(isHeading() and hasText("Essentials"))
        robot.eventuallyQuantities("Change of clothes" to 2, "Phone" to null)
        robot.waitForText("×2")
        robot.waitForText("2 days", substring = true)

        robot.back()
        robot.waitFor(hasText("2 days", substring = true))
    }

    @Test
    fun q7_withoutDatesTheTripIsOneDay() {
        robot.createList("Essentials")

        robot.eventuallyQuantities("Change of clothes" to 1)
        robot.waitForText("×1")
    }

    @Test
    fun q8_mergedDuplicatesKeepTheLargestQuantity() {
        robot.openTab("Templates")
        robot.waitForText("Essentials")
        robot.createTemplate("Beach", listOf("Towel", "change of clothes"))
        robot.openCard("Beach")
        robot.addQuantity("change of clothes", 5)
        robot.addQuantity("Towel", 3, perDay = true)
        robot.waitForText("1 per day, max 3")
        robot.back()
        robot.openTab("Lists")

        robot.openNewListSheet("Beach", "Essentials")
        robot.tapButton("Add trip dates")
        robot.pickTripDates(friday, sunday)
        robot.tapButton("Create")

        // Essentials comes first, so its spelling and position win; Beach's ×5 beats 2 days (Q-8).
        robot.eventuallyQuantities("Change of clothes" to 5, "Towel" to 2)
    }

    @Test
    fun q9a_changingTripDatesKeepsQuantities() {
        robot.openNewListSheet("Essentials")
        robot.tapButton("Add trip dates")
        robot.pickTripDates(friday, sunday)
        robot.tapButton("Create")
        robot.eventuallyQuantities("Change of clothes" to 2)

        robot.menu("Change trip dates")
        robot.pickTripDates(friday, LocalDate.of(2027, 6, 18))

        robot.waitForText("7 days", substring = true)
        robot.eventuallyQuantities("Change of clothes" to 2)
        robot.undo()
        robot.waitForText("2 days", substring = true)
    }

    @Test
    fun q5_quantityChangesInAListCanBeUndone() {
        robot.createList("Work")
        robot.eventuallyQuantities("Laptop" to null)

        robot.addQuantity("Laptop", 2)
        robot.eventuallyQuantities("Laptop" to 2)
        robot.changeQuantity("×2", 4)
        robot.eventuallyQuantities("Laptop" to 4)

        robot.undo()
        robot.eventuallyQuantities("Laptop" to 2)
        robot.undo()
        robot.eventuallyQuantities("Laptop" to null)
        robot.redo()
        robot.eventuallyQuantities("Laptop" to 2)
    }
}
