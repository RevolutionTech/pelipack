package com.revolutiontech.pelipack.feature.lists

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.data.domain.CreateListFromTemplatesUseCase
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.testing.FakePackingListRepository
import com.revolutiontech.pelipack.core.testing.FakeTemplateRepository
import com.revolutiontech.pelipack.core.testing.MainDispatcherRule
import java.time.LocalDate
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

    private fun TestScope.newListViewModel(savedState: SavedStateHandle = SavedStateHandle()): NewListViewModel {
        val viewModel =
            NewListViewModel(templates, CreateListFromTemplatesUseCase(templates, lists), savedState)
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
    fun `TD10 summary counts packing items and to-dos separately`() = runTest {
        val abroad = templates.createWithItems(
            "Abroad",
            listOf(NewTemplateItem("Adapter"), NewTemplateItem("Check passport", null, ItemType.TODO)),
        )
        val viewModel = newListViewModel()

        viewModel.onToggleTemplate(abroad)

        assertThat(viewModel.uiState.value.itemCount).isEqualTo(1)
        assertThat(viewModel.uiState.value.todoCount).isEqualTo(1)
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

    @Test
    fun `Q6 trip dates set per-day quantities and are saved on the list`() = runTest {
        val essentials = templates.createWithItems(
            "Essentials",
            listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7))),
        )
        val viewModel = newListViewModel()
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))

        viewModel.eventFlow.test {
            viewModel.onToggleTemplate(essentials)
            viewModel.onTripDatesChange(dates)
            assertThat(viewModel.uiState.value.tripDates).isEqualTo(dates)
            viewModel.onCreate(name = "")

            val list = lists.current.getValue((awaitItem() as NewListEvent.Created).listId)
            assertThat(list.tripDates).isEqualTo(dates)
            assertThat(list.items.single().quantity).isEqualTo(2)
        }
        assertThat(viewModel.uiState.value.tripDates).isNull()
    }

    @Test
    fun `Q7 without dates a per-day item gets 1`() = runTest {
        val essentials = templates.createWithItems(
            "Essentials",
            listOf(NewTemplateItem("Socks", QuantityRule.PerDay(7))),
        )
        val viewModel = newListViewModel()

        viewModel.eventFlow.test {
            viewModel.onToggleTemplate(essentials)
            viewModel.onTripDatesChange(TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)))
            viewModel.onTripDatesChange(null)
            viewModel.onCreate(name = "")

            val list = lists.current.getValue((awaitItem() as NewListEvent.Created).listId)
            assertThat(list.tripDates).isNull()
            assertThat(list.items.single().quantity).isEqualTo(1)
        }
    }

    @Test
    fun `trip dates survive process death`() = runTest {
        val savedState = SavedStateHandle()
        val dates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13))
        newListViewModel(savedState).onTripDatesChange(dates)

        assertThat(newListViewModel(savedState).uiState.value.tripDates).isEqualTo(dates)
    }
}
