package com.packinglist.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithText
import com.google.common.truth.Truth.assertThat
import com.packinglist.e2e.PackingListRobot.Companion.isHeading
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Test

/** Product spec §4.4: starting a list from templates. */
@HiltAndroidTest
class NewListEndToEndTest : EndToEndTest() {
    @Test
    fun scenario1_itemsFollowTemplateOrderNotSelectionOrder() {
        robot.waitForText("No packing lists yet")

        robot.openNewListSheet("International", "Essentials")
        composeRule.onNodeWithText("15 items and 2 to-dos from 2 templates").assertIsDisplayed()
        robot.tapButton("Create")

        robot.waitFor(isHeading() and hasText("Essentials + International"))
        // To-dos come first, so the last items are below the screen: scroll through the list.
        val expected = listOf(
            "Phone", "Phone charger", "Wallet", "Keys", "ID", "Medication", "Toothbrush", "Toothpaste",
            "Change of clothes", "Passport", "Visa documents", "Travel adapter", "Foreign currency",
            "Travel insurance details", "Copies of documents",
        )
        robot.eventually("Expected unchecked $expected") { robot.allUnchecked() == expected }
        robot.eventuallyTodos("Check passport expiry", "Tell your bank you're travelling")

        robot.back()
        robot.waitForText("0 of 15 packed")
        robot.waitForText("2 to-dos left")
        robot.waitFor(hasText("Essentials + International") and hasClickAction())
    }

    @Test
    fun scenario7_duplicateItemsAcrossTemplatesAreMerged() {
        robot.openTab("Templates")
        robot.waitForText("Essentials")
        robot.createTemplate("Toiletries", listOf("toothbrush", "Sunscreen"))
        robot.openTab("Lists")

        robot.openNewListSheet("Essentials", "Toiletries")
        composeRule.onNodeWithText("10 items from 2 templates").assertIsDisplayed()
        robot.tapButton("Create")

        // "toothbrush" matches Essentials' "Toothbrush": the first one is kept (N-7).
        robot.eventuallyUnchecked(
            "Phone", "Phone charger", "Wallet", "Keys", "ID", "Medication", "Toothbrush", "Toothpaste",
            "Change of clothes", "Sunscreen",
        )
    }

    @Test
    fun n3_typedNameOverridesTheDefaultName() {
        robot.createList("Work", name = "Berlin offsite")

        robot.waitFor(isHeading() and hasText("Berlin offsite"))
    }

    @Test
    fun e14_blankListFocusesTheTitle() {
        robot.openNewListSheet()
        composeRule.onNodeWithText("No templates selected: you'll start with a blank list.").assertIsDisplayed()
        robot.tapButton("Create")

        robot.waitFor(isHeading() and isFocused())
        robot.typeInFocusedField("Weekend")
        robot.addItem("Toothbrush")
        robot.back()

        robot.waitFor(hasText("Weekend") and hasClickAction())
        robot.waitForText("0 of 1 packed")
    }

    @Test
    fun n1_sheetOffersTemplatesInTemplateOrder() {
        robot.openNewListSheet()

        robot.eventually("templates in seed order") {
            robot.sheetTemplateOrder() == listOf("Essentials", "Work", "International")
        }
        assertThat(robot.sheetTemplateOrder()).containsExactly("Essentials", "Work", "International").inOrder()
    }
}
