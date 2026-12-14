package com.packinglist.core.data.domain

import com.google.common.truth.Truth.assertThat
import com.packinglist.core.testing.FakePackingListRepository
import com.packinglist.core.testing.FakeTemplateRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CreateListFromTemplatesUseCaseTest {
    private val templates = FakeTemplateRepository()
    private val lists = FakePackingListRepository()
    private val createList = CreateListFromTemplatesUseCase(templates, lists)

    @Test
    fun `N6 items follow template order, not selection order`() = runTest {
        val a = templates.create("A", listOf("a1", "a2"))
        templates.create("B", listOf("b1"))
        val c = templates.create("C", listOf("c1", "c2"))

        val id = createList(linkedSetOf(c, a), name = "")

        assertThat(lists.items(id).map { it.text }).containsExactly("a1", "a2", "c1", "c2").inOrder()
    }

    @Test
    fun `N7 duplicates are merged and the first spelling wins`() = runTest {
        val essentials = templates.create("Essentials", listOf("Phone charger", "Toothbrush"))
        val toiletries = templates.create("Toiletries", listOf(" toothbrush ", "Toothpaste", "TOOTHPASTE"))

        val id = createList(setOf(toiletries, essentials), name = "")

        assertThat(lists.items(id).map { it.text })
            .containsExactly("Phone charger", "Toothbrush", "Toothpaste")
            .inOrder()
    }

    @Test
    fun `N3 blank name defaults to template names joined in template order`() = runTest {
        val essentials = templates.create("Essentials", listOf("x"))
        val beach = templates.create("Beach", listOf("y"))

        val id = createList(setOf(beach, essentials), name = "  ")

        assertThat(lists.current.getValue(id).name).isEqualTo("Essentials + Beach")
    }

    @Test
    fun `N2 no templates selected makes an empty list with the given name`() = runTest {
        val id = createList(emptySet(), name = "Weekend")

        assertThat(lists.current.getValue(id).name).isEqualTo("Weekend")
        assertThat(lists.items(id)).isEmpty()
    }

    @Test
    fun `N8 all items start unchecked`() = runTest {
        val t = templates.create("T", listOf("a", "b"))
        val id = createList(setOf(t), name = "")
        assertThat(lists.items(id).none { it.isChecked }).isTrue()
    }

    @Test
    fun `mergeKey ignores case and whitespace`() {
        assertThat(mergeKey("  Travel   Adapter ")).isEqualTo(mergeKey("travel adapter"))
        assertThat(mergeKey("Socks")).isNotEqualTo(mergeKey("Sock"))
    }
}
