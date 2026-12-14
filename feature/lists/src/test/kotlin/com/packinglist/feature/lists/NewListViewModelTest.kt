package com.packinglist.feature.lists

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.packinglist.core.data.domain.CreateListFromTemplatesUseCase
import com.packinglist.core.testing.FakePackingListRepository
import com.packinglist.core.testing.FakeTemplateRepository
import com.packinglist.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val templates = FakeTemplateRepository()
    private val lists = FakePackingListRepository()

    private fun TestScope.newListViewModel(): NewListViewModel {
        val viewModel =
            NewListViewModel(templates, CreateListFromTemplatesUseCase(templates, lists), SavedStateHandle())
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun `scenario 1 list uses template order, not selection order`() = runTest {
        val essentials = templates.create("Essentials", listOf("Phone", "Wallet"))
        templates.create("Toiletries", listOf("Toothbrush"))
        val beach = templates.create("Beach", listOf("Towel"))
        val viewModel = newListViewModel()

        viewModel.eventFlow.test {
            viewModel.onToggleTemplate(beach)
            viewModel.onToggleTemplate(essentials)
            assertThat(viewModel.uiState.value.defaultName).isEqualTo("Essentials + Beach")
            viewModel.onCreate(name = "")

            val created = awaitItem() as NewListEvent.Created
            val list = lists.current.getValue(created.listId)
            assertThat(list.name).isEqualTo("Essentials + Beach")
            assertThat(list.items.map { it.text }).containsExactly("Phone", "Wallet", "Towel").inOrder()
            assertThat(list.items.none { it.isChecked }).isTrue()
            assertThat(created.focusTitle).isFalse()
        }
    }

    @Test
    fun `scenario 7 summary counts items after merging duplicates`() = runTest {
        val essentials = templates.create("Essentials", listOf("Phone charger", "Toothbrush"))
        val toiletries = templates.create("Toiletries", listOf("toothbrush", "Toothpaste"))
        val viewModel = newListViewModel()

        viewModel.onToggleTemplate(toiletries)
        viewModel.onToggleTemplate(essentials)

        assertThat(viewModel.uiState.value.itemCount).isEqualTo(3)
        assertThat(viewModel.uiState.value.selectedCount).isEqualTo(2)
    }

    @Test
    fun `N1 templates are offered in template order with item counts`() = runTest {
        templates.create("Essentials", listOf("Phone", "Wallet"))
        templates.create("Beach", listOf("Towel"))
        val viewModel = newListViewModel()

        assertThat(viewModel.uiState.value.templates.map { it.name to it.itemCount })
            .containsExactly("Essentials" to 2, "Beach" to 1)
            .inOrder()
    }

    @Test
    fun `N2 E14 no templates and no name creates a blank list with the title focused`() = runTest {
        val viewModel = newListViewModel()

        viewModel.eventFlow.test {
            viewModel.onCreate(name = "  ")

            val created = awaitItem() as NewListEvent.Created
            assertThat(created.focusTitle).isTrue()
            assertThat(lists.current.getValue(created.listId).items).isEmpty()
        }
    }

    @Test
    fun `N3 a typed name wins over the default name`() = runTest {
        val beach = templates.create("Beach", listOf("Towel"))
        val viewModel = newListViewModel()
        viewModel.onToggleTemplate(beach)

        viewModel.eventFlow.test {
            viewModel.onCreate(name = "Lisbon")

            val created = awaitItem() as NewListEvent.Created
            assertThat(lists.current.getValue(created.listId).name).isEqualTo("Lisbon")
        }
        assertThat(viewModel.uiState.value.selectedCount).isEqualTo(0)
    }
}
