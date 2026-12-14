package com.packinglist.feature.editor

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.common.truth.Truth.assertThat
import com.packinglist.core.designsystem.theme.PackingListTheme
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

    private fun show(uiState: EditorUiState, actions: EditorActions = EditorActions()) {
        composeRule.setContent {
            PackingListTheme(dynamicColor = false) {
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
}
