package com.revolutiontech.pelipack.e2e

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextRange
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Drives the app the way a user does, through visible text and accessibility labels only. Tests
 * read as user stories; when the UI changes, this is the one place to update.
 *
 * Room writes happen off the main thread, which Compose's idling does not track, so every
 * lookup after a write waits for the expected node instead of asserting at once.
 */
class PelipackRobot(private val rule: ComposeTestRule) {
    // region Waiting

    fun waitFor(matcher: SemanticsMatcher, timeoutMs: Long = TIMEOUT_MS) {
        rule.waitUntil(timeoutMs) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    fun waitForText(text: String, substring: Boolean = false) = waitFor(hasText(text, substring = substring))

    fun waitUntilGone(matcher: SemanticsMatcher) {
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(matcher).fetchSemanticsNodes().isEmpty() }
    }

    /** Waits until [condition] holds, then returns; fails with [message] on timeout. */
    fun eventually(message: String, condition: () -> Boolean) {
        try {
            rule.waitUntil(TIMEOUT_MS) { condition() }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError(message, e)
        }
    }

    // endregion

    // region Navigation

    fun openTab(label: String) {
        rule.onNode(hasText(label) and isSelectable()).performClick()
        rule.waitForIdle()
    }

    fun back() {
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
    }

    fun openCard(name: String) {
        waitFor(hasText(name) and hasClickAction())
        rule.onNode(hasText(name) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    fun longPressCard(name: String) {
        waitFor(hasText(name) and hasClickAction())
        rule.onNode(hasText(name) and hasClickAction()).performTouchInput { longClick() }
        rule.waitForIdle()
    }

    // endregion

    // region Settings (product spec §4.8)

    /**
     * Exports to [file]. The system "save" picker can't be driven in a test, so its answer is stubbed
     * with Espresso-Intents; the test class needs an `IntentsRule`.
     */
    fun exportTo(file: File) {
        respondToPicker(Intent.ACTION_CREATE_DOCUMENT, file)
        openTab("Settings")
        rule.onNode(hasText("Export to file") and hasClickAction()).performClick()
        waitForText("Exported", substring = true)
    }

    /** Picks [file] for import (stubbed like [exportTo]) and waits for the Add or Replace dialog. */
    fun importFrom(file: File) {
        pickForImport(file)
        waitForText("Import this file?")
    }

    /** Taps Import from file and answers the picker with [file], without waiting for what follows. */
    fun pickForImport(file: File) {
        respondToPicker(Intent.ACTION_OPEN_DOCUMENT, file)
        openTab("Settings")
        rule.onNode(hasText("Import from file") and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    private fun respondToPicker(action: String, file: File) {
        intending(hasAction(action)).respondWith(
            Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file))),
        )
    }

    /** The number of list cards called [name] on the screen. */
    fun cardCount(name: String): Int = rule.onAllNodes(hasText(name) and hasClickAction()).fetchSemanticsNodes().size

    // endregion

    // region Lists screen and New list sheet

    /** Opens the New list sheet, selects [templates] in the given order, and creates the list. */
    fun createList(vararg templates: String, name: String? = null) {
        openNewListSheet(*templates)
        if (name != null) rule.onNode(hasText("List name (optional)") and hasSetTextAction()).performTextInput(name)
        rule.onNode(hasText("Create") and hasClickAction()).performClick()
        waitFor(hasContentDescription("More options"))
    }

    /** Opens the New list sheet and selects [templates], without creating the list. */
    fun openNewListSheet(vararg templates: String) {
        rule.onNode(hasContentDescription("New list") and hasClickAction()).performClick()
        waitForText("Create")
        templates.forEach { template ->
            waitFor(hasText(template) and hasClickAction())
            rule.onNode(hasText(template) and hasClickAction()).performClick()
        }
        rule.waitForIdle()
    }

    /** Template names in the order the New list sheet offers them (N-1). */
    fun sheetTemplateOrder(): List<String> = rule.onAllNodes(isToggleable() and hasClickAction())
        .fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { node -> node.config[SemanticsProperties.Text].first().text }

    // endregion

    // region Templates

    /** From the Templates tab: creates a template with [name] and [items], then returns to the tab. */
    fun createTemplate(name: String, items: List<String>) {
        rule.onNode(hasContentDescription("New template") and hasClickAction()).performClick()
        waitFor(isHeading() and hasSetTextAction() and isFocused())
        rule.onNode(isHeading() and hasSetTextAction()).performTextInput(name)
        addItem(items.joinToString("\n"))
        back()
        waitFor(hasText(name) and hasClickAction())
    }

    fun moveTemplate(name: String, label: String) = accessibilityAction(hasText(name) and hasClickAction(), label)

    /** Template names in screen order, on the Templates tab (T-1). */
    fun templateOrder(): List<String> = rule.onAllNodes(hasClickAction() and hasAnyText() and !isSelectable())
        .fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { node -> node.config[SemanticsProperties.Text].first().text }

    // endregion

    // region Dialogs and snackbars

    /** Taps [label] in the open dialog or on the snackbar (text buttons, not icons). */
    fun tapButton(label: String) {
        waitFor(hasText(label) and hasClickAction())
        rule.onNode(hasText(label) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    fun tapIcon(description: String) {
        rule.onNode(hasContentDescription(description) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    // endregion

    // region Editor

    fun menu(item: String) {
        rule.onNodeWithContentDescription("More options").performClick()
        waitForText(item)
        rule.onNode(hasText(item) and hasClickAction()).performClick()
        rule.waitForIdle()
    }

    fun undo() {
        rule.onNodeWithContentDescription("Undo").performClick()
        rule.waitForIdle()
    }

    fun redo() {
        rule.onNodeWithContentDescription("Redo").performClick()
        rule.waitForIdle()
    }

    fun setTitle(title: String) {
        rule.onNode(hasSetTextAction() and isHeading()).performTextReplacement(title)
    }

    /** Taps "Add item" and types [text] into the new, focused item. Lines become separate items. */
    fun addItem(text: String) {
        rule.onNode(hasText("Add item") and hasClickAction()).performClick()
        typeIntoNewItem(text)
    }

    /**
     * Adds a to-do with [text] (TD-3): from the overflow menu, or with [fromSection] from the To do
     * section's "Add to-do" row, which exists once the list has a to-do.
     */
    fun addTodo(text: String, fromSection: Boolean = false) {
        if (fromSection) rule.onNode(hasText("Add to-do") and hasClickAction()).performClick() else menu("Add to-do")
        typeIntoNewItem(text)
    }

    /** Makes [item] a to-do, or a to-do a packing item, with its TalkBack action (TD-4). */
    fun makeTodo(item: String) = accessibilityAction(hasText(item) and hasSetTextAction(), "Make to-do")

    fun makePackingItem(item: String) = accessibilityAction(hasText(item) and hasSetTextAction(), "Make packing item")

    private fun typeIntoNewItem(text: String) {
        val newItem = isFocused() and hasSetTextAction() and !isHeading() and hasEditableText("")
        waitFor(newItem)
        rule.onNode(newItem).performTextInput(text)
        rule.waitForIdle()
    }

    /** Types at the end of the focused field, e.g. "\n" for Enter. */
    fun typeInFocusedField(text: String) {
        rule.onNode(isFocused() and hasSetTextAction()).performTextInput(text)
        rule.waitForIdle()
    }

    fun item(text: String): SemanticsNodeInteraction = rule.onNode(hasText(text) and hasSetTextAction())

    /** Taps into an item's text, placing the cursor at its end. */
    fun focusItem(text: String) {
        item(text).performClick()
        waitFor(isFocused() and hasText(text))
    }

    /** Taps into an item and moves the cursor to the start of its text. */
    fun focusItemAtStart(text: String) {
        focusItem(text)
        item(text).performTextInputSelection(TextRange(0))
        rule.waitForIdle()
    }

    /** Taps into the (only) empty item. */
    fun focusEmptyItem() {
        val empty = hasSetTextAction() and !isHeading() and hasEditableText("")
        waitFor(empty)
        rule.onNode(empty).performClick()
        waitFor(empty and isFocused())
    }

    fun renameItem(from: String, to: String) {
        item(from).performTextReplacement(to)
        rule.waitForIdle()
    }

    fun toggle(item: String) {
        rule.onNode(hasContentDescription(item) and isToggleable()).performClick()
        rule.waitForIdle()
    }

    /** Runs a TalkBack custom action, such as "Move to top", on the node matching [matcher] (E-33). */
    fun accessibilityAction(matcher: SemanticsMatcher, label: String) {
        val node = rule.onNode(matcher).fetchSemanticsNode()
        val action = node.config[SemanticsActions.CustomActions].first { it.label == label }
        rule.runOnIdle { action.action() }
        rule.waitForIdle()
    }

    fun moveItem(item: String, label: String) = accessibilityAction(hasText(item) and hasSetTextAction(), label)

    /**
     * Item texts in screen order, split into unchecked packing items, checked items and unchecked
     * to-dos (the rows above the "Pack" heading, TD-2), read from their checkboxes. A checkbox reads
     * "Socks, quantity 3"; the quantity is left out here, see [quantities].
     */
    fun checklist(): Checklist {
        val packTop = rule.onAllNodes(hasText("Pack") and isHeading() and !hasSetTextAction())
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.positionInRoot
            ?.y
        val boxes = checkboxNodes().map { (description, checked, y) ->
            Triple(description.replace(QUANTITY_SUFFIX, ""), checked, packTop != null && y < packTop)
        }
        return Checklist(
            unchecked = boxes.filter { !it.second && !it.third }.map { it.first },
            checked = boxes.filter { it.second }.map { it.first },
            todos = boxes.filter { !it.second && it.third }.map { it.first },
        )
    }

    /**
     * Every unchecked packing item in order, for lists taller than the screen: scrolls the editor
     * from top to bottom collecting items, then back to the top. Item texts must be unique.
     */
    fun allUnchecked(): List<String> = collectWhileScrolling { it.unchecked }

    /** Every checked item in order, scrolling like [allUnchecked]: checked items sit at the bottom. */
    fun allChecked(): List<String> = collectWhileScrolling { it.checked }

    private fun collectWhileScrolling(part: (Checklist) -> List<String>): List<String> {
        val list = rule.onNode(hasScrollToIndexAction())
        list.performScrollToIndex(0)
        rule.waitForIdle()
        val seen = LinkedHashSet<String>()
        var unchangedSwipes = 0
        while (unchangedSwipes < 2) {
            val before = seen.size
            seen += part(checklist())
            if (seen.size == before) unchangedSwipes++ else unchangedSwipes = 0
            list.performTouchInput { swipeUp() }
            rule.waitForIdle()
        }
        list.performScrollToIndex(0)
        rule.waitForIdle()
        return seen.toList()
    }

    /** Item texts in the To do section, unchecked only (TD-2). */
    fun eventuallyTodos(vararg items: String) {
        eventually("Expected to-dos ${items.toList()} but was ${checklist().todos}") {
            checklist().todos == items.toList()
        }
    }

    /** Each list item's quantity, or null, read from what TalkBack says for its checkbox (Q-12). */
    fun quantities(): Map<String, Int?> = checkboxDescriptions().associate { (description, _) ->
        description.replace(QUANTITY_SUFFIX, "") to QUANTITY_SUFFIX.find(description)?.groupValues?.get(1)?.toInt()
    }

    fun eventuallyQuantities(vararg expected: Pair<String, Int?>) {
        eventually("Expected quantities ${expected.toList()} but was ${quantities()}") {
            val actual = quantities()
            expected.all { (item, quantity) -> item in actual && actual[item] == quantity }
        }
    }

    private fun checkboxDescriptions(): List<Pair<String, Boolean>> =
        checkboxNodes().map { (description, checked, _) -> description to checked }

    private fun checkboxNodes(): List<Triple<String, Boolean, Float>> =
        rule.onAllNodes(isToggleable() and hasAnyContentDescription()).fetchSemanticsNodes()
            .sortedBy { it.positionInRoot.y }
            .map { node ->
                Triple(
                    node.config[SemanticsProperties.ContentDescription].single(),
                    node.config.getOrNull(SemanticsProperties.ToggleableState) == ToggleableState.On,
                    node.positionInRoot.y,
                )
            }

    /**
     * Sets the quantity of an item that has none yet: focus it, tap "Add quantity", type [quantity]
     * and tap Done. With [perDay], a template item gets 1 per day up to [quantity] (Q-4).
     */
    fun addQuantity(item: String, quantity: Int, perDay: Boolean = false) {
        focusItem(item)
        tapIcon("Add quantity")
        waitForText("Done")
        if (perDay) tapButton("Per day")
        setQuantityField(if (perDay) "Maximum" else "Quantity", quantity)
        tapButton("Done")
        waitUntilGone(hasText("Done"))
    }

    /** Opens the quantity sheet from a quantity shown as [label] (e.g. "×3") and sets [quantity]. */
    fun changeQuantity(label: String, quantity: Int) {
        rule.onNode(hasText(label) and hasClickAction()).performClick()
        waitForText("Done")
        setQuantityField("Quantity", quantity)
        tapButton("Done")
        waitUntilGone(hasText("Done"))
    }

    private fun setQuantityField(label: String, quantity: Int) {
        rule.onNode(hasText(label) and hasSetTextAction()).performTextReplacement(quantity.toString())
        rule.waitForIdle()
    }

    /**
     * In an open date range picker, types [start] and [end] in its text input mode (replacing any
     * dates already there) and confirms.
     * Typing avoids scrolling through calendar months, which differs between devices.
     */
    fun pickTripDates(start: LocalDate, end: LocalDate) {
        waitFor(hasContentDescription("Switch to text input mode"))
        rule.onNode(hasContentDescription("Switch to text input mode") and hasClickAction()).performClick()
        rule.waitForIdle()
        rule.onNode(hasText("Start date", substring = true) and hasSetTextAction())
            .performTextReplacement(start.format(PICKER_DIGITS))
        rule.onNode(hasText("End date", substring = true) and hasSetTextAction())
            .performTextReplacement(end.format(PICKER_DIGITS))
        tapButton("OK")
    }

    /** The template editor has no checkboxes: its items are the editable fields below the title. */
    fun templateItems(): List<String> = rule.onAllNodes(hasSetTextAction() and !isHeading()).fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config[SemanticsProperties.EditableText].text }

    fun eventuallyChecklist(expected: Checklist) =
        eventually("Expected $expected but was ${checklist()}") { checklist() == expected }

    fun eventuallyUnchecked(vararg items: String) {
        eventually("Expected unchecked ${items.toList()} but was ${checklist().unchecked}") {
            checklist().unchecked == items.toList()
        }
    }

    // endregion

    fun countOf(text: String) = rule.onAllNodesWithText(text).fetchSemanticsNodes().size

    /** [unchecked] holds packing items only; unchecked to-dos are in [todos]. */
    data class Checklist(
        val unchecked: List<String>,
        val checked: List<String> = emptyList(),
        val todos: List<String> = emptyList(),
    )

    companion object {
        // Generous for slow CI emulators (software rendering); waits end as soon as their
        // condition holds, so only a failing test waits this long.
        const val TIMEOUT_MS = 30_000L

        private val QUANTITY_SUFFIX = Regex(", quantity (\\d+)$")

        /** The en-US date input takes digits only, month first: 06112027. */
        private val PICKER_DIGITS = DateTimeFormatter.ofPattern("MMddyyyy")

        fun isToggleable() = SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState)

        fun isHeading() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

        fun hasAnyContentDescription() = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

        fun hasEditableText(text: String) = SemanticsMatcher("EditableText = '$text'") {
            it.config.getOrNull(SemanticsProperties.EditableText)?.text == text
        }

        fun hasAnyText() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
    }
}
