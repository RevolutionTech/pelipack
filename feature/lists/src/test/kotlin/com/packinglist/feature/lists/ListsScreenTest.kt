package com.packinglist.feature.lists

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.packinglist.core.designsystem.theme.PackingListTheme
import com.packinglist.core.model.ItemPreview
import com.packinglist.core.model.ListSummary
import com.packinglist.core.model.TripDates
import java.time.Instant
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ListsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(uiState: ListsUiState, darkTheme: Boolean = false) {
        composeRule.setContent {
            PackingListTheme(darkTheme = darkTheme) {
                ListsScreen(
                    uiState = uiState,
                    onOpenList = {},
                    onNewList = {},
                    onToggleSelection = {},
                    onClearSelection = {},
                    onArchiveSelection = {},
                    onDeleteSelection = {},
                )
            }
        }
    }

    private val empty = ListsUiState(isLoading = false)

    private val lists = ListsUiState(
        isLoading = false,
        lists = listOf(
            ListSummary(
                id = 1,
                name = "Lisbon",
                checkedCount = 3,
                totalCount = 8,
                previewItems = listOf(ItemPreview("Passport"), ItemPreview("Socks", 2), ItemPreview("Charger")),
                updatedAt = Instant.EPOCH,
                archivedAt = null,
                tripDates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)),
                openTodoCount = 2,
            ),
            ListSummary(
                id = 2,
                name = "Weekend hike",
                checkedCount = 5,
                totalCount = 5,
                previewItems = emptyList(),
                updatedAt = Instant.EPOCH,
                archivedAt = null,
            ),
        ),
    )

    @Test
    fun `B3 L9 the empty Lists screen shows the logo above its text`() {
        show(empty)

        composeRule.onNodeWithText("No packing lists yet").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/lists_empty.png")
    }

    // The app follows the system's dark mode, so the logo's colors come from values-night: set it here too.
    @Test
    @Config(qualifiers = "+night")
    fun `B3 B4 the empty Lists screen in dark theme`() {
        show(empty, darkTheme = true)

        composeRule.onNodeWithText("No packing lists yet").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/lists_empty_dark.png")
    }

    @Test
    fun `B4 TD11 cards show progress, open to-dos and the Packed mark`() {
        show(lists)

        composeRule.onNodeWithText("3 of 8 packed").assertIsDisplayed()
        composeRule.onNodeWithText("2 to-dos left").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/lists_cards.png")
    }
}
