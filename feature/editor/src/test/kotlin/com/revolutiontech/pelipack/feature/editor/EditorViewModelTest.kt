package com.revolutiontech.pelipack.feature.editor

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewListItem
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.testing.FakePackingListRepository
import com.revolutiontech.pelipack.core.testing.FakeTemplateRepository
import com.revolutiontech.pelipack.core.testing.MainDispatcherRule
import com.revolutiontech.pelipack.core.ui.SnackbarController
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val lists = FakePackingListRepository()
    private val templates = FakeTemplateRepository()

    private fun TestScope.editorFor(listId: Long, isTemplate: Boolean = false): EditorViewModel {
        val viewModel = EditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("id" to listId, "isTemplate" to isTemplate)),
            lists = lists,
            templates = templates,
            snackbar = SnackbarController(),
            appScope = backgroundScope,
        )
        // uiState is shared WhileSubscribed: keep a subscriber, as the screen would.
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    private fun EditorViewModel.unchecked() = uiState.value.uncheckedItems.map { it.text }

    private fun EditorViewModel.checked() = uiState.value.checkedItems.map { it.text }

    private fun EditorViewModel.todos() = uiState.value.todoItems.map { it.text }

    private fun EditorViewModel.idOf(text: String) = uiState.value.allItems.first { it.text == text }.id

    /** A list with to-dos "T1", "T2" and packing items "A" (quantity 2), "B", "C". */
    private suspend fun listWithTodos(): Long = lists.createList(
        "Trip",
        listOf(
            NewListItem("A", 2),
            NewListItem("T1", type = ItemType.TODO),
            NewListItem("B"),
            NewListItem("T2", type = ItemType.TODO),
            NewListItem("C"),
        ),
        tripDates = null,
    )

    @Test
    fun `scenario 2 unchecking returns an item after the item it followed`() = runTest {
        val listId = lists.createList("Trip", listOf("A", "B", "C"))
        val editor = editorFor(listId)

        editor.onCheckedChange(editor.idOf("B"), true)
        assertThat(editor.unchecked()).containsExactly("A", "C").inOrder()
        assertThat(editor.checked()).containsExactly("B")

        editor.onDragMove(editor.idOf("C"), editor.idOf("A"))
        editor.onDragStop()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("C", "A").inOrder()

        editor.onCheckedChange(editor.idOf("B"), false)
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("C", "A", "B").inOrder()
    }

    @Test
    fun `E40 uncheck all then undo restores checked states`() = runTest {
        val listId = lists.createList("Trip", listOf("A", "B", "C"))
        val editor = editorFor(listId)
        editor.onCheckedChange(editor.idOf("A"), true)
        editor.onCheckedChange(editor.idOf("C"), true)

        editor.onUncheckAll()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("A", "B", "C").inOrder()

        editor.onUndo()
        runCurrent()
        assertThat(editor.checked()).containsExactly("A", "C").inOrder()
        assertThat(editor.unchecked()).containsExactly("B")
    }

    @Test
    fun `scenario 4 undo reverts several steps in reverse order and redo replays them`() = runTest {
        val listId = lists.createList("Trip", listOf("A", "B"))
        val editor = editorFor(listId)

        editor.onCheckedChange(editor.idOf("A"), true)
        editor.onAddItem()
        runCurrent()
        val newId = checkNotNull(editor.uiState.value.focusRequest).let { (it.target as FieldTarget.Item).id }
        editor.onItemTextChange(newId, "Sunscreen")
        editor.onItemFocusChange(newId, focused = false)
        runCurrent()
        editor.onMoveItem(editor.idOf("Sunscreen"), MoveDirection.TOP)
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("Sunscreen", "B").inOrder()

        editor.onUndo()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("B", "Sunscreen").inOrder()
        editor.onUndo()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("B")
        editor.onUndo()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("A", "B").inOrder()
        assertThat(editor.uiState.value.canUndo).isFalse()

        repeat(3) {
            editor.onRedo()
            runCurrent()
        }
        assertThat(editor.unchecked()).containsExactly("Sunscreen", "B").inOrder()
        assertThat(editor.checked()).containsExactly("A")
    }

    @Test
    fun `E11 Enter splits the item at the cursor and focuses the new item`() = runTest {
        val listId = lists.createList("Trip", listOf("Socks", "Hat"))
        val editor = editorFor(listId)
        val socks = editor.idOf("Socks")

        editor.onItemTextChange(socks, "Soc\nks")
        runCurrent()

        assertThat(editor.unchecked()).containsExactly("Soc", "ks", "Hat").inOrder()
        val request = checkNotNull(editor.uiState.value.focusRequest)
        assertThat(request.target).isEqualTo(FieldTarget.Item(editor.idOf("ks")))
        assertThat(request.cursor).isEqualTo(0)
    }

    @Test
    fun `E11 Enter at the start of the first item opens an empty item above it`() = runTest {
        // Regression: the item was blanked, its text moved to a new item below, and the blank
        // original was then discarded on focus loss, so the new line vanished at once.
        val listId = lists.createList("Trip", listOf("Socks", "Hat"))
        val editor = editorFor(listId)
        val socks = editor.idOf("Socks")
        editor.onItemFocusChange(socks, focused = true)

        editor.onItemTextChange(socks, "\nSocks")
        runCurrent()

        assertThat(editor.unchecked()).containsExactly("", "Socks", "Hat").inOrder()
        assertThat(editor.idOf("Socks")).isEqualTo(socks)
        val request = checkNotNull(editor.uiState.value.focusRequest)
        assertThat(request.target).isEqualTo(FieldTarget.Item(socks))
        assertThat(request.cursor).isEqualTo(0)

        // The empty item stays until the user leaves it blank; typing into it fills it in.
        val blank = editor.uiState.value.uncheckedItems.first().id
        editor.onItemFocusChange(blank, focused = true)
        editor.onItemTextChange(blank, "Passport")
        editor.onItemFocusChange(blank, focused = false)
        runCurrent()
        assertThat(lists.items(listId).map { it.text }).containsExactly("Passport", "Socks", "Hat").inOrder()

        // One Undo removes the new item together with what was typed into it (scenario 4 rule).
        editor.onUndo()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("Socks", "Hat").inOrder()
    }

    @Test
    fun `E11 Enter at the start keeps the item's identity for earlier undo steps`() = runTest {
        val listId = lists.createList("Trip", listOf("Socks", "Hat"))
        val editor = editorFor(listId)
        editor.onCheckedChange(editor.idOf("Hat"), true)
        editor.onCheckedChange(editor.idOf("Hat"), false)
        val hat = editor.idOf("Hat")

        editor.onItemTextChange(hat, "\nHat")
        runCurrent()
        editor.onUndo() // removes the empty item
        editor.onUndo() // undoes "uncheck Hat"
        runCurrent()

        assertThat(editor.checked()).containsExactly("Hat")
    }

    @Test
    fun `E12 pasting several lines creates one item per non-blank line`() = runTest {
        val listId = lists.createList("Trip", listOf("Hat"))
        val editor = editorFor(listId)

        editor.onItemTextChange(editor.idOf("Hat"), "Hat\nSocks\n\n  Shirt  \n")
        runCurrent()

        assertThat(editor.unchecked()).containsExactly("Hat", "Socks", "Shirt").inOrder()
    }

    @Test
    fun `E52 a burst of typing is saved debounced and undone as one step`() = runTest {
        val listId = lists.createList("Trip", listOf("S"))
        val editor = editorFor(listId)
        val id = editor.idOf("S")

        editor.onItemTextChange(id, "So")
        editor.onItemTextChange(id, "Soc")
        editor.onItemTextChange(id, "Sock")
        assertThat(lists.items(listId).single().text).isEqualTo("S")

        advanceTimeBy(PERSIST_DELAY_MS)
        runCurrent()
        assertThat(lists.items(listId).single().text).isEqualTo("Sock")

        editor.onUndo()
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("S")
        assertThat(lists.items(listId).single().text).isEqualTo("S")
    }

    @Test
    fun `E13 a new item left blank is discarded without an undo step`() = runTest {
        val listId = lists.createList("Trip", listOf("Hat"))
        val editor = editorFor(listId)

        editor.onAddItem()
        runCurrent()
        val newId = (checkNotNull(editor.uiState.value.focusRequest).target as FieldTarget.Item).id
        assertThat(editor.unchecked()).hasSize(2)

        editor.onItemFocusChange(newId, focused = false)
        runCurrent()

        assertThat(editor.unchecked()).containsExactly("Hat")
        assertThat(editor.uiState.value.canUndo).isFalse()
    }

    @Test
    fun `E23 backspace in an empty item deletes it and focuses the previous item`() = runTest {
        val listId = lists.createList("Trip", listOf("Hat", "Socks"))
        val editor = editorFor(listId)
        val socks = editor.idOf("Socks")
        editor.onItemTextChange(socks, "")

        editor.onBackspaceInEmptyItem(socks)
        runCurrent()

        assertThat(editor.unchecked()).containsExactly("Hat")
        assertThat(editor.uiState.value.focusRequest?.target).isEqualTo(FieldTarget.Item(editor.idOf("Hat")))
    }

    @Test
    fun `E50 undoing a delete restores text, checked state and position`() = runTest {
        val listId = lists.createList("Trip", listOf("A", "B", "C"))
        val editor = editorFor(listId)
        editor.onCheckedChange(editor.idOf("B"), true)
        val before = lists.items(listId)

        editor.onDeleteItem(editor.idOf("B"))
        runCurrent()
        assertThat(editor.checked()).isEmpty()

        editor.onUndo()
        runCurrent()
        assertThat(lists.items(listId)).isEqualTo(before)

        editor.onRedo()
        runCurrent()
        assertThat(lists.items(listId).map { it.text }).containsExactly("A", "C").inOrder()
    }

    @Test
    fun `E21 renaming the title is saved and undoable`() = runTest {
        val listId = lists.createList("Trip", listOf("A"))
        val editor = editorFor(listId)

        editor.onTitleChange("Beach trip")
        advanceTimeBy(PERSIST_DELAY_MS)
        runCurrent()
        assertThat(lists.current.getValue(listId).name).isEqualTo("Beach trip")

        editor.onUndo()
        runCurrent()
        assertThat(editor.uiState.value.title).isEqualTo("Trip")
        assertThat(lists.current.getValue(listId).name).isEqualTo("Trip")
    }

    @Test
    fun `E22 pending text is written when the screen stops`() = runTest {
        val listId = lists.createList("Trip", listOf("A"))
        val editor = editorFor(listId)

        editor.onItemTextChange(editor.idOf("A"), "Apples")
        editor.onStop()
        runCurrent()

        assertThat(lists.items(listId).single().text).isEqualTo("Apples")
    }

    @Test
    fun `E33 move actions reorder unchecked items`() = runTest {
        val listId = lists.createList("Trip", listOf("A", "B", "C"))
        val editor = editorFor(listId)

        editor.onMoveItem(editor.idOf("A"), MoveDirection.DOWN)
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("B", "A", "C").inOrder()

        editor.onMoveItem(editor.idOf("B"), MoveDirection.BOTTOM)
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("A", "C", "B").inOrder()
    }

    @Test
    fun `A2 archived lists are read-only`() = runTest {
        val listId = lists.createList("Trip", listOf("A"))
        lists.setArchived(setOf(listId), archived = true)
        val editor = editorFor(listId)

        editor.onCheckedChange(editor.idOf("A"), true)
        editor.onItemTextChange(editor.idOf("A"), "Changed")
        editor.onAddItem()
        advanceTimeBy(PERSIST_DELAY_MS)
        runCurrent()

        assertThat(editor.uiState.value.isReadOnly).isTrue()
        assertThat(lists.items(listId).map { it.text to it.isChecked }).containsExactly("A" to false)
    }

    @Test
    fun `E14 a new empty list asks to focus the title`() = runTest {
        val listId = lists.createList("", emptyList())
        val viewModel = EditorViewModel(
            savedStateHandle = SavedStateHandle(mapOf("id" to listId, "isTemplate" to false, "focusTitle" to true)),
            lists = lists,
            templates = templates,
            snackbar = SnackbarController(),
            appScope = backgroundScope,
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()

        assertThat(viewModel.uiState.value.focusRequest?.target).isEqualTo(FieldTarget.Title)
    }

    @Test
    fun `T4 the template editor edits template items`() = runTest {
        val templateId = templates.create("Beach", listOf("Towel"))
        val editor = editorFor(templateId, isTemplate = true)

        editor.onItemTextChange(editor.idOf("Towel"), "Towel\nSunscreen")
        runCurrent()

        assertThat(editor.uiState.value.isTemplate).isTrue()
        assertThat(templates.current.single().items.map { it.text }).containsExactly("Towel", "Sunscreen").inOrder()
    }

    private companion object {
        const val PERSIST_DELAY_MS = 1_000L
    }

    private fun EditorViewModel.quantityOf(text: String) =
        (uiState.value.uncheckedItems + uiState.value.checkedItems).first { it.text == text }.quantity

    @Test
    fun `Q4 Q5 setting, changing and removing a quantity are undoable steps`() = runTest {
        val listId = lists.createList("Trip", listOf(NewListItem("Socks")), tripDates = null)
        val editor = editorFor(listId)
        val socks = editor.idOf("Socks")

        editor.onQuantityChange(socks, QuantityRule.Fixed(3))
        editor.onQuantityChange(socks, QuantityRule.Fixed(4))
        editor.onQuantityChange(socks, null)
        runCurrent()
        assertThat(editor.quantityOf("Socks")).isNull()
        assertThat(lists.items(listId).single().quantity).isNull()

        editor.onUndo()
        runCurrent()
        assertThat(editor.quantityOf("Socks")).isEqualTo(QuantityRule.Fixed(4))
        editor.onUndo()
        runCurrent()
        assertThat(lists.items(listId).single().quantity).isEqualTo(3)
        editor.onUndo()
        runCurrent()
        assertThat(editor.quantityOf("Socks")).isNull()
        assertThat(editor.uiState.value.canUndo).isFalse()

        editor.onRedo()
        runCurrent()
        assertThat(editor.quantityOf("Socks")).isEqualTo(QuantityRule.Fixed(3))
    }

    @Test
    fun `Q2 a list stores per-day input as a plain number`() = runTest {
        val listId = lists.createList("Trip", listOf("Socks"))
        val editor = editorFor(listId)

        editor.onQuantityChange(editor.idOf("Socks"), QuantityRule.PerDay(5))
        runCurrent()

        assertThat(lists.items(listId).single().quantity).isEqualTo(5)
        assertThat(editor.quantityOf("Socks")).isEqualTo(QuantityRule.Fixed(5))
    }

    @Test
    fun `Q5 setting the same quantity adds no undo step`() = runTest {
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 2)), tripDates = null)
        val editor = editorFor(listId)

        editor.onQuantityChange(editor.idOf("Socks"), QuantityRule.Fixed(2))
        runCurrent()

        assertThat(editor.uiState.value.canUndo).isFalse()
    }

    @Test
    fun `Q3 the template editor sets per-day rules`() = runTest {
        val templateId = templates.create("Beach", listOf("Socks"))
        val editor = editorFor(templateId, isTemplate = true)

        editor.onQuantityChange(editor.idOf("Socks"), QuantityRule.PerDay(7))
        runCurrent()

        assertThat(templates.current.single().items.single().quantity).isEqualTo(QuantityRule.PerDay(7))
        assertThat(editor.quantityOf("Socks")).isEqualTo(QuantityRule.PerDay(7))
        editor.onUndo()
        runCurrent()
        assertThat(templates.current.single().items.single().quantity).isNull()
    }

    @Test
    fun `Q9a changing trip dates keeps every item and can be undone`() = runTest {
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 2), NewListItem("Hat")), dates)
        val editor = editorFor(listId)
        val itemsBefore = lists.items(listId)
        assertThat(editor.uiState.value.tripDates).isEqualTo(dates)

        val later = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 18))
        editor.onTripDatesChange(later)
        runCurrent()
        assertThat(editor.uiState.value.tripDates).isEqualTo(later)
        assertThat(lists.items(listId)).isEqualTo(itemsBefore)

        editor.onTripDatesChange(null)
        runCurrent()
        assertThat(editor.uiState.value.tripDates).isNull()
        assertThat(lists.items(listId)).isEqualTo(itemsBefore)

        editor.onUndo()
        editor.onUndo()
        runCurrent()
        assertThat(editor.uiState.value.tripDates).isEqualTo(dates)
    }

    @Test
    fun `Q9a archived lists keep their dates read-only`() = runTest {
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 2)), dates)
        lists.setArchived(setOf(listId), archived = true)
        val editor = editorFor(listId)

        editor.onTripDatesChange(null)
        editor.onQuantityChange(editor.idOf("Socks"), QuantityRule.Fixed(9))
        runCurrent()

        assertThat(lists.current.getValue(listId).tripDates).isEqualTo(dates)
        assertThat(lists.items(listId).single().quantity).isEqualTo(2)
    }

    @Test
    fun `Q10 Enter keeps the quantity on the original item and the new item has none`() = runTest {
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 3)), tripDates = null)
        val editor = editorFor(listId)
        val socks = editor.idOf("Socks")

        editor.onItemTextChange(socks, "Socks\nHat")
        runCurrent()
        assertThat(editor.quantityOf("Socks")).isEqualTo(QuantityRule.Fixed(3))
        assertThat(editor.quantityOf("Hat")).isNull()

        editor.onItemTextChange(socks, "\nSocks")
        runCurrent()
        assertThat(lists.items(listId).map { it.text to it.quantity })
            .containsExactly("" to null, "Socks" to 3, "Hat" to null)
            .inOrder()
    }

    @Test
    fun `Q10 deleting an item and undoing restores its quantity`() = runTest {
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 3)), tripDates = null)
        val editor = editorFor(listId)

        editor.onDeleteItem(editor.idOf("Socks"))
        runCurrent()
        editor.onUndo()
        runCurrent()

        assertThat(lists.items(listId).single().quantity).isEqualTo(3)
    }

    @Test
    fun `Q10 save as template turns quantities into fixed ones`() = runTest {
        val listId = lists.createList("Trip", listOf(NewListItem("Socks", 3), NewListItem("Hat")), tripDates = null)
        val editor = editorFor(listId)

        editor.onSaveAsTemplate()
        runCurrent()

        assertThat(templates.current.single().items.map { it.text to it.quantity })
            .containsExactly("Socks" to QuantityRule.Fixed(3), "Hat" to null)
            .inOrder()
    }

    @Test
    fun `Q10 duplicating a template keeps its rules`() = runTest {
        val templateId = templates.createWithItems("Beach", listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7))))
        val editor = editorFor(templateId, isTemplate = true)

        editor.onDuplicate()
        runCurrent()

        assertThat(templates.current.last().items.single().quantity).isEqualTo(QuantityRule.PerDay(7))
    }

    @Test
    fun `TD2 to-dos are shown in their own section before packing items`() = runTest {
        val editor = editorFor(listWithTodos())

        assertThat(editor.todos()).containsExactly("T1", "T2").inOrder()
        assertThat(editor.unchecked()).containsExactly("A", "B", "C").inOrder()
        assertThat(editor.uiState.value.hasTodos).isTrue()
    }

    @Test
    fun `D-9 a list without to-dos has no To do section`() = runTest {
        val editor = editorFor(lists.createList("Trip", listOf("A")))

        assertThat(editor.uiState.value.hasTodos).isFalse()
    }

    @Test
    fun `TD3 Add to-do adds a focused empty to-do after the last to-do`() = runTest {
        val listId = listWithTodos()
        val editor = editorFor(listId)

        editor.onAddTodo()
        runCurrent()

        val todos = editor.uiState.value.todoItems
        assertThat(todos.map { it.text }).containsExactly("T1", "T2", "").inOrder()
        assertThat(editor.uiState.value.focusRequest?.target).isEqualTo(FieldTarget.Item(todos.last().id))
    }

    @Test
    fun `TD4 making a packing item a to-do drops its quantity and undo restores type, place and quantity`() = runTest {
        val listId = listWithTodos()
        val editor = editorFor(listId)

        editor.onItemTypeChange(editor.idOf("A"), ItemType.TODO)
        runCurrent()
        assertThat(editor.todos()).containsExactly("T1", "T2", "A").inOrder()
        assertThat(editor.unchecked()).containsExactly("B", "C").inOrder()
        assertThat(lists.items(listId).single { it.text == "A" }.quantity).isNull()

        editor.onUndo()
        runCurrent()
        assertThat(editor.todos()).containsExactly("T1", "T2").inOrder()
        assertThat(editor.unchecked()).containsExactly("A", "B", "C").inOrder()
        assertThat(lists.items(listId).single { it.text == "A" }.quantity).isEqualTo(2)

        editor.onRedo()
        runCurrent()
        assertThat(editor.todos()).containsExactly("T1", "T2", "A").inOrder()
    }

    @Test
    fun `TD4 making a to-do a packing item puts it at the top of the packing items`() = runTest {
        val editor = editorFor(listWithTodos())

        editor.onItemTypeChange(editor.idOf("T1"), ItemType.PACK)
        runCurrent()

        assertThat(editor.todos()).containsExactly("T2")
        assertThat(editor.unchecked()).containsExactly("T1", "A", "B", "C").inOrder()
    }

    @Test
    fun `TD5 Enter in a to-do creates a to-do`() = runTest {
        val editor = editorFor(listWithTodos())

        editor.onItemTextChange(editor.idOf("T1"), "T1\nT3")
        runCurrent()

        assertThat(editor.todos()).containsExactly("T1", "T3", "T2").inOrder()
    }

    @Test
    fun `TD6 moves and drags stay within the section`() = runTest {
        val editor = editorFor(listWithTodos())

        editor.onMoveItem(editor.idOf("C"), MoveDirection.TOP)
        runCurrent()
        assertThat(editor.unchecked()).containsExactly("C", "A", "B").inOrder()

        editor.onMoveItem(editor.idOf("T1"), MoveDirection.BOTTOM)
        runCurrent()
        assertThat(editor.todos()).containsExactly("T2", "T1").inOrder()

        editor.onDragMove(editor.idOf("A"), editor.idOf("T2"))
        editor.onDragStop()
        runCurrent()
        assertThat(editor.todos()).containsExactly("T2", "T1").inOrder()
        assertThat(editor.unchecked()).containsExactly("C", "A", "B").inOrder()
    }

    @Test
    fun `TD7 checked to-dos come first in the checked section`() = runTest {
        val editor = editorFor(listWithTodos())

        editor.onCheckedChange(editor.idOf("B"), true)
        editor.onCheckedChange(editor.idOf("T2"), true)
        runCurrent()

        assertThat(editor.checked()).containsExactly("T2", "B").inOrder()
        assertThat(editor.todos()).containsExactly("T1")
    }

    @Test
    fun `TD8 to-dos take no quantity`() = runTest {
        val listId = listWithTodos()
        val editor = editorFor(listId)

        editor.onQuantityChange(editor.idOf("T1"), QuantityRule.Fixed(3))
        runCurrent()

        assertThat(lists.items(listId).single { it.text == "T1" }.quantity).isNull()
        assertThat(editor.uiState.value.canUndo).isFalse()
    }

    @Test
    fun `TD12 save as template keeps the types`() = runTest {
        val editor = editorFor(listWithTodos())

        editor.onSaveAsTemplate()
        runCurrent()

        assertThat(templates.current.single().items.map { it.text to it.type })
            .containsExactly(
                "T1" to ItemType.TODO,
                "T2" to ItemType.TODO,
                "A" to ItemType.PACK,
                "B" to ItemType.PACK,
                "C" to ItemType.PACK,
            ).inOrder()
    }

    @Test
    fun `TD4 the template editor converts items too`() = runTest {
        val templateId = templates.createWithItems("Abroad", listOf(NewTemplateItem("Adapter")))
        val editor = editorFor(templateId, isTemplate = true)

        editor.onItemTypeChange(editor.idOf("Adapter"), ItemType.TODO)
        runCurrent()

        assertThat(editor.todos()).containsExactly("Adapter")
        assertThat(templates.current.single().items.single().type).isEqualTo(ItemType.TODO)
    }
}
