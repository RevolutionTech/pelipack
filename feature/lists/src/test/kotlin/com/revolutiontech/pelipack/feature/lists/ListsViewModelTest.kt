package com.revolutiontech.pelipack.feature.lists

import androidx.lifecycle.SavedStateHandle
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.testing.FakePackingListRepository
import com.revolutiontech.pelipack.core.testing.MainDispatcherRule
import com.revolutiontech.pelipack.core.ui.SnackbarController
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val lists = FakePackingListRepository()

    private fun TestScope.listsViewModel(): ListsViewModel {
        val viewModel = ListsViewModel(lists, SnackbarController(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    private fun ListsViewModel.names() = uiState.value.lists.map { it.name }

    @Test
    fun `L1 lists are ordered by most recently modified`() = runTest {
        val first = lists.createList("First", listOf("A"))
        lists.createList("Second", listOf("B"))
        val viewModel = listsViewModel()
        assertThat(viewModel.names()).containsExactly("Second", "First").inOrder()

        lists.rename(first, "First again")
        runCurrent()

        assertThat(viewModel.names()).containsExactly("First again", "Second").inOrder()
    }

    @Test
    fun `L7 L8 archiving the selection removes those lists and clears selection`() = runTest {
        val keep = lists.createList("Keep", emptyList())
        val archive = lists.createList("Archive me", emptyList())
        val viewModel = listsViewModel()

        viewModel.onToggleSelection(archive)
        assertThat(viewModel.uiState.value.isSelecting).isTrue()
        viewModel.onArchiveSelection()
        runCurrent()

        assertThat(viewModel.uiState.value.lists.map { it.id }).containsExactly(keep)
        assertThat(viewModel.uiState.value.isSelecting).isFalse()
        assertThat(lists.current.getValue(archive).isArchived).isTrue()
    }

    @Test
    fun `L8 delete removes the selected lists`() = runTest {
        val a = lists.createList("A", emptyList())
        val b = lists.createList("B", emptyList())
        val viewModel = listsViewModel()

        viewModel.onToggleSelection(a)
        viewModel.onToggleSelection(b)
        viewModel.onDeleteSelection()
        runCurrent()

        assertThat(viewModel.uiState.value.lists).isEmpty()
        assertThat(lists.current).isEmpty()
    }

    @Test
    fun `L2 L3 summaries report packed progress`() = runTest {
        val id = lists.createList("Trip", listOf("A", "B"))
        lists.items(id).forEach { lists.setChecked(it.id, true) }
        val viewModel = listsViewModel()

        val summary = viewModel.uiState.value.lists.single()
        assertThat(summary.checkedCount).isEqualTo(2)
        assertThat(summary.isPacked).isTrue()
    }
}
