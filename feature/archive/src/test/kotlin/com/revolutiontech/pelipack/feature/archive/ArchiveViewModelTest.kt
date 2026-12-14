package com.revolutiontech.pelipack.feature.archive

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
class ArchiveViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val lists = FakePackingListRepository()

    private fun TestScope.archiveViewModel(): ArchiveViewModel {
        val viewModel = ArchiveViewModel(lists, SnackbarController(), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `A1 shows archived lists, most recently archived first`() = runTest {
        val first = lists.createList("First", emptyList())
        val second = lists.createList("Second", emptyList())
        lists.createList("Active", emptyList())
        lists.setArchived(setOf(first), archived = true)
        lists.setArchived(setOf(second), archived = true)

        val viewModel = archiveViewModel()

        assertThat(viewModel.uiState.value.lists.map { it.name }).containsExactly("Second", "First").inOrder()
    }

    @Test
    fun `scenario 6 unarchiving moves the list back to active lists`() = runTest {
        val id = lists.createList("Trip", emptyList())
        lists.setArchived(setOf(id), archived = true)
        val viewModel = archiveViewModel()

        viewModel.onToggleSelection(id)
        viewModel.onUnarchiveSelection()
        runCurrent()

        assertThat(viewModel.uiState.value.lists).isEmpty()
        assertThat(lists.current.getValue(id).isArchived).isFalse()
    }

    @Test
    fun `A4 delete removes archived lists permanently`() = runTest {
        val id = lists.createList("Trip", emptyList())
        lists.setArchived(setOf(id), archived = true)
        val viewModel = archiveViewModel()

        viewModel.onToggleSelection(id)
        viewModel.onDeleteSelection()
        runCurrent()

        assertThat(lists.current).isEmpty()
    }
}
