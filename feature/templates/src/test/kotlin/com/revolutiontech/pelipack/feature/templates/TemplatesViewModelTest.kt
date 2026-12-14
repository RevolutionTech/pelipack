package com.revolutiontech.pelipack.feature.templates

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.revolutiontech.pelipack.core.testing.FakeTemplateRepository
import com.revolutiontech.pelipack.core.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TemplatesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val templates = FakeTemplateRepository()

    private fun TestScope.templatesViewModel(): TemplatesViewModel {
        val viewModel = TemplatesViewModel(templates)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    private fun TemplatesViewModel.names() = uiState.value.templates.map { it.name }

    private suspend fun seed() = listOf("A", "B", "C").map { templates.create(it, listOf("item")) }

    @Test
    fun `T1 templates are shown in template order with item counts`() = runTest {
        seed()
        val viewModel = templatesViewModel()

        assertThat(viewModel.names()).containsExactly("A", "B", "C").inOrder()
        assertThat(viewModel.uiState.value.templates.map { it.itemCount }).containsExactly(1, 1, 1)
    }

    @Test
    fun `T2 dragging reorders and saves the order when the drag ends`() = runTest {
        val (a, _, c) = seed()
        val viewModel = templatesViewModel()

        viewModel.onDragMove(c, a)
        assertThat(viewModel.names()).containsExactly("C", "A", "B").inOrder()
        assertThat(templates.current.map { it.name }).containsExactly("A", "B", "C").inOrder()

        viewModel.onDragStop()
        runCurrent()

        assertThat(templates.current.map { it.name }).containsExactly("C", "A", "B").inOrder()
        assertThat(viewModel.names()).containsExactly("C", "A", "B").inOrder()
    }

    @Test
    fun `T2 E33 accessibility moves reorder templates`() = runTest {
        val (a, b, c) = seed()
        val viewModel = templatesViewModel()

        viewModel.onMove(a, TemplateMove.DOWN)
        runCurrent()
        assertThat(viewModel.names()).containsExactly("B", "A", "C").inOrder()

        viewModel.onMove(c, TemplateMove.TOP)
        runCurrent()
        assertThat(viewModel.names()).containsExactly("C", "B", "A").inOrder()

        viewModel.onMove(c, TemplateMove.BOTTOM)
        runCurrent()
        assertThat(viewModel.names()).containsExactly("B", "A", "C").inOrder()

        viewModel.onMove(b, TemplateMove.UP)
        runCurrent()
        assertThat(viewModel.names()).containsExactly("B", "A", "C").inOrder()
    }

    @Test
    fun `T3 new template opens the editor for an empty template`() = runTest {
        val viewModel = templatesViewModel()

        viewModel.eventFlow.test {
            viewModel.onCreateTemplate()

            val event = awaitItem() as TemplatesEvent.OpenTemplate
            assertThat(event.isNew).isTrue()
            assertThat(templates.current.single { it.id == event.id }.items).isEmpty()
        }
    }
}
