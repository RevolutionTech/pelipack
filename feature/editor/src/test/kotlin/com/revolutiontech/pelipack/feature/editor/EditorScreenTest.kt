package com.revolutiontech.pelipack.feature.editor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.designsystem.theme.PelipackTheme
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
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
class EditorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val state = EditorUiState(
        isLoading = false,
        title = "Beach weekend",
        uncheckedItems = listOf(EditorItem(1, "Towel", false), EditorItem(2, "Sunscreen", false)),
        checkedItems = listOf(EditorItem(3, "Swimsuit", true)),
        canUndo = true,
    )

    private fun show(uiState: EditorUiState, actions: EditorActions = EditorActions(), darkTheme: Boolean = false) {
        composeRule.setContent {
            PelipackTheme(darkTheme = darkTheme) {
                EditorScreen(uiState = uiState, actions = actions)
            }
        }
    }

    @Test
    fun `E2 checked items are shown under a checked header`() {
        show(state)

        composeRule.onNodeWithText("1 checked item").assertIsDisplayed()
        composeRule.onNodeWithText("Swimsuit").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_list.png")
    }

    @Test
    fun `E3 tapping a checkbox reports the new checked state`() {
        var change: Pair<Long, Boolean>? = null
        show(state, EditorActions(onCheckedChange = { id, checked -> change = id to checked }))

        composeRule.onNodeWithContentDescription("Towel").performClick()

        assertThat(change).isEqualTo(1L to true)
    }

    @Test
    fun `E13 showing items does not report them as unfocused`() {
        // Regression: onFocusChanged's initial "not focused" event made the ViewModel discard
        // every blank item as soon as it was added, so "Add item" did nothing.
        val focusEvents = mutableListOf<Pair<Long, Boolean>>()
        show(
            state.copy(uncheckedItems = state.uncheckedItems + EditorItem(4, "", false)),
            EditorActions(onItemFocusChange = { id, focused -> focusEvents += id to focused }),
        )

        composeRule.waitForIdle()

        assertThat(focusEvents).isEmpty()
    }

    @Test
    fun `E51 undo and redo buttons follow the history`() {
        var undone = false
        show(state, EditorActions(onUndo = { undone = true }))

        composeRule.onNodeWithContentDescription("Redo").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Undo").performClick()

        assertThat(undone).isTrue()
    }

    @Test
    fun `A2 an archived list shows the banner and no undo`() {
        show(state.copy(isArchived = true, canUndo = false))

        composeRule.onNodeWithText("This list is archived").assertIsDisplayed()
        composeRule.onNodeWithText("Unarchive").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Undo").assertDoesNotExist()
        // Read-only checkboxes still expose their state to accessibility services.
        composeRule.onNodeWithContentDescription("Swimsuit").assertIsOn().assertIsNotEnabled()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_archived.png")
    }

    @Test
    fun `T4 the template editor has no checkboxes`() {
        show(
            EditorUiState(isLoading = false, isTemplate = true, title = "Beach", uncheckedItems = state.uncheckedItems),
        )

        composeRule.onNodeWithContentDescription("Towel").assertDoesNotExist()
        composeRule.onNodeWithText("Towel").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_template.png")
    }

    private val withQuantities = state.copy(
        uncheckedItems = listOf(
            EditorItem(1, "Towel", false, QuantityRule.Fixed(2)),
            EditorItem(2, "Sunscreen", false),
        ),
        checkedItems = listOf(EditorItem(3, "Swimsuit", true, QuantityRule.Fixed(3))),
        tripDates = TripDates(LocalDate.of(2027, 6, 12), LocalDate.of(2027, 6, 14)),
    )

    @Test
    fun `Q2 Q9 quantities follow item text and the trip dates show under the title`() {
        show(withQuantities)

        composeRule.onNodeWithText("×2").assertIsDisplayed()
        composeRule.onNodeWithText("×3").assertIsDisplayed()
        composeRule.onNodeWithText("2 days", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Towel, quantity 2").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_list_quantities.png")
    }

    @Test
    fun `Q4 the quantity sheet changes a list item's quantity`() {
        var change: Pair<Long, QuantityRule?>? = null
        show(withQuantities, EditorActions(onQuantityChange = { id, quantity -> change = id to quantity }))

        composeRule.onNodeWithText("×2").performClick()
        composeRule.onNodeWithText("Quantity of Towel").assertIsDisplayed()
        composeRule.onNodeWithText("Per day").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Increase quantity").performClick()
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()

        assertThat(change).isEqualTo(1L to QuantityRule.Fixed(3))
    }

    @Test
    fun `Q4 removing a quantity reports null`() {
        var change: Pair<Long, QuantityRule?>? = 0L to null
        show(withQuantities, EditorActions(onQuantityChange = { id, quantity -> change = id to quantity }))

        composeRule.onNodeWithText("×3").performClick()
        composeRule.onNodeWithText("Remove quantity").performClick()
        composeRule.waitForIdle()

        assertThat(change).isEqualTo(3L to null)
    }

    @Test
    fun `Q3 a template item can switch to 1 per day with a typed maximum`() {
        var change: Pair<Long, QuantityRule?>? = null
        show(
            state.copy(
                isTemplate = true,
                uncheckedItems = listOf(EditorItem(1, "Socks", false, QuantityRule.Fixed(2))),
                checkedItems = emptyList(),
            ),
            EditorActions(onQuantityChange = { id, quantity -> change = id to quantity }),
        )

        composeRule.onNodeWithText("×2").performClick()
        composeRule.onNodeWithText("Per day").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("7")).performTextReplacement("10")
        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()

        assertThat(change).isEqualTo(1L to QuantityRule.PerDay(10))
    }

    @Test
    fun `Q3 template rules show as 1 per day`() {
        show(
            state.copy(
                isTemplate = true,
                uncheckedItems = listOf(
                    EditorItem(1, "Socks", false, QuantityRule.PerDay(7)),
                    EditorItem(2, "Charger", false, QuantityRule.Fixed(1)),
                    EditorItem(3, "Passport", false),
                ),
                checkedItems = emptyList(),
            ),
        )

        composeRule.onNodeWithText("1 per day, max 7").assertIsDisplayed()
        composeRule.onNodeWithText("×1").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_template_quantities.png")
    }

    @Test
    fun `Q4 the template quantity sheet`() {
        composeRule.setContent {
            PelipackTheme {
                androidx.compose.material3.Surface {
                    QuantitySheetContent(
                        itemText = "Socks",
                        initial = QuantityRule.PerDay(7),
                        allowPerDay = true,
                        onDone = {},
                        onRemove = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("1 for each day of the trip, up to 7. Without trip dates, 1.").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_quantity_sheet.png")
    }

    @Test
    fun `Q11 archived lists show quantities without a way to change them`() {
        show(withQuantities.copy(isArchived = true))

        composeRule.onNodeWithText("×2").assertIsDisplayed()
        composeRule.onNode(hasText("×2") and hasClickAction()).assertDoesNotExist()
        composeRule.onNode(hasClickAction() and hasText("2 days", substring = true)).assertDoesNotExist()
    }

    private val todoState = state.copy(
        todoItems = listOf(
            EditorItem(10, "Charge devices", false, type = ItemType.TODO),
            EditorItem(11, "Water the plants", false, type = ItemType.TODO),
        ),
        uncheckedItems = state.uncheckedItems.take(1) + EditorItem(2, "Sunscreen", false, QuantityRule.Fixed(2)),
        checkedItems = listOf(
            EditorItem(12, "Book taxi", true, type = ItemType.TODO),
            EditorItem(3, "Swimsuit", true),
        ),
    )

    @Test
    fun `TD2 TD3 to-dos have their own section with a heading and an Add to-do row`() {
        var addedTodo = false
        show(todoState, EditorActions(onAddTodo = { addedTodo = true }))

        composeRule.onNodeWithText("To do").assertIsDisplayed()
        composeRule.onNodeWithText("Pack").assertIsDisplayed()
        composeRule.onNodeWithText("2 checked items").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_todos.png")

        composeRule.onNodeWithText("Add to-do").performClick()
        assertThat(addedTodo).isTrue()
    }

    @Test
    fun `D-9 without to-dos there are no section headings`() {
        show(state)

        composeRule.onNodeWithText("To do").assertDoesNotExist()
        composeRule.onNodeWithText("Pack").assertDoesNotExist()
        composeRule.onNodeWithText("Add to-do").assertDoesNotExist()
    }

    @Test
    fun `TD4 the focused item's menu makes it a to-do`() {
        var change: Pair<Long, ItemType>? = null
        show(state.copy(focusedItemId = 1), EditorActions(onItemTypeChange = { id, type -> change = id to type }))

        composeRule.onNodeWithContentDescription("Item options").performClick()
        composeRule.onNodeWithText("Make to-do").performClick()

        assertThat(change).isEqualTo(1L to ItemType.TODO)
    }

    @Test
    fun `TD8 a focused to-do offers no quantity but can become a packing item`() {
        var change: Pair<Long, ItemType>? = null
        show(
            todoState.copy(focusedItemId = 10),
            EditorActions(onItemTypeChange = { id, type -> change = id to type }),
        )

        composeRule.onNodeWithContentDescription("Add quantity").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Item options").performClick()
        composeRule.onNodeWithText("Make packing item").performClick()

        assertThat(change).isEqualTo(10L to ItemType.PACK)
    }

    @Test
    fun `B4 the editor in dark theme`() {
        show(todoState, darkTheme = true)

        composeRule.onNodeWithText("To do").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage("src/test/screenshots/editor_todos_dark.png")
    }
}
