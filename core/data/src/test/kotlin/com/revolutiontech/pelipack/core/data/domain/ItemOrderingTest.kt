package com.revolutiontech.pelipack.core.data.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ItemOrderingTest {
    @Test
    fun `move to top places item before the first item`() {
        assertThat(
            ItemOrdering.move(listOf(1L, 2L, 3L), itemId = 3, beforeId = 1),
        ).containsExactly(3L, 1L, 2L).inOrder()
    }

    @Test
    fun `move to bottom with null target goes after the last unchecked item`() {
        val order = ItemOrdering.move(listOf(1L, 2L, 3L, 4L), itemId = 1, beforeId = null, checked = setOf(4L))
        assertThat(order).containsExactly(2L, 3L, 1L, 4L).inOrder()
    }

    @Test
    fun `move across interleaved checked items lands directly before the target`() {
        // 2 and 4 are checked; the user drags 5 above 3 in the unchecked section.
        val order = ItemOrdering.move(listOf(1L, 2L, 3L, 4L, 5L), itemId = 5, beforeId = 3, checked = setOf(2L, 4L))
        assertThat(order).containsExactly(1L, 2L, 5L, 3L, 4L).inOrder()
    }

    @Test
    fun `product spec scenario 2 - unchecked item returns after the item it followed`() {
        // [A, B, C]; check B; drag C above A; uncheck B -> unchecked shows [C, A, B].
        val order = ItemOrdering.move(listOf(A, B, C), itemId = C, beforeId = A, checked = setOf(B))
        assertThat(order).containsExactly(C, A, B).inOrder()
    }

    @Test
    fun `E11 insert before the first item puts new items at the top`() {
        assertThat(
            ItemOrdering.insertBefore(listOf(1L, 2L, 3L), newIds = listOf(9L), beforeId = 1),
        ).containsExactly(9L, 1L, 2L, 3L).inOrder()
    }

    @Test
    fun `insert before an item that follows a checked item goes directly before it`() {
        assertThat(
            ItemOrdering.insertBefore(listOf(1L, 2L, 3L), newIds = listOf(9L), beforeId = 3, checked = setOf(2L)),
        ).containsExactly(1L, 2L, 9L, 3L).inOrder()
    }

    @Test
    fun `insert before an unknown item falls back to after the last unchecked item`() {
        assertThat(
            ItemOrdering.insertBefore(listOf(1L, 2L), newIds = listOf(9L), beforeId = 42, checked = setOf(2L)),
        ).containsExactly(1L, 9L, 2L).inOrder()
    }

    @Test
    fun `insert after an item puts new items directly below it`() {
        val order = ItemOrdering.insertAfter(listOf(1L, 2L, 3L), newIds = listOf(10L, 11L), afterId = 1)
        assertThat(order).containsExactly(1L, 10L, 11L, 2L, 3L).inOrder()
    }

    @Test
    fun `insert with null anchor goes after the last unchecked item`() {
        val order =
            ItemOrdering.insertAfter(
                listOf(1L, 2L, 3L),
                newIds = listOf(10L),
                afterId = null,
                checked = setOf(2L, 3L),
            )
        assertThat(order).containsExactly(1L, 10L, 2L, 3L).inOrder()
    }

    @Test
    fun `insert into a list where everything is checked goes first`() {
        val order =
            ItemOrdering.insertAfter(
                listOf(1L, 2L),
                newIds = listOf(10L),
                afterId = null,
                checked = setOf(1L, 2L),
            )
        assertThat(order).containsExactly(10L, 1L, 2L).inOrder()
    }

    @Test
    fun `restore puts items back at their old positions`() {
        val order = ItemOrdering.restore(listOf(1L, 3L, 5L), restored = listOf(4L to 3, 2L to 1))
        assertThat(order).containsExactly(1L, 2L, 3L, 4L, 5L).inOrder()
    }

    @Test
    fun `reorder keeps unknown ids out and missing ids at the end`() {
        val order = ItemOrdering.reorder(listOf(1L, 2L, 3L, 4L), desired = listOf(3L, 99L, 1L))
        assertThat(order).containsExactly(3L, 1L, 2L, 4L).inOrder()
    }

    // To-dos (product spec §4.7): 10 and 11 are to-dos, 1-3 packing items.

    @Test
    fun `normalize puts to-dos first and keeps relative order within each type`() {
        val order = ItemOrdering.normalize(listOf(1L, 10L, 2L, 11L, 3L), todos = TODOS)
        assertThat(order).containsExactly(10L, 11L, 1L, 2L, 3L).inOrder()
    }

    @Test
    fun `moving a packing item before a to-do keeps it in the packing items`() {
        val order = ItemOrdering.move(listOf(10L, 11L, 1L, 2L, 3L), itemId = 3, beforeId = 10, todos = TODOS)
        assertThat(order).containsExactly(10L, 11L, 1L, 2L, 3L).inOrder()
    }

    @Test
    fun `moving a to-do to the end goes after the last unchecked to-do`() {
        val order = ItemOrdering.move(listOf(10L, 11L, 1L, 2L), itemId = 10, beforeId = null, todos = TODOS)
        assertThat(order).containsExactly(11L, 10L, 1L, 2L).inOrder()
    }

    @Test
    fun `a new to-do with a packing anchor goes after the last unchecked to-do`() {
        val order = ItemOrdering.insertAfter(listOf(10L, 11L, 1L, 2L), listOf(12L), afterId = 2, todos = TODOS + 12L)
        assertThat(order).containsExactly(10L, 11L, 12L, 1L, 2L).inOrder()
    }

    @Test
    fun `the first to-do goes at the very top`() {
        val order = ItemOrdering.insertAfter(listOf(1L, 2L), listOf(12L), afterId = null, todos = setOf(12L))
        assertThat(order).containsExactly(12L, 1L, 2L).inOrder()
    }

    @Test
    fun `a packing item inserted with no anchor and no packing items goes after the to-dos`() {
        val order = ItemOrdering.insertAfter(listOf(10L, 11L), listOf(1L), afterId = null, todos = TODOS)
        assertThat(order).containsExactly(10L, 11L, 1L).inOrder()
    }

    @Test
    fun `insert before the first packing item stays after the to-dos`() {
        val order = ItemOrdering.insertBefore(listOf(10L, 1L, 2L), listOf(3L), beforeId = 1, todos = setOf(10L))
        assertThat(order).containsExactly(10L, 3L, 1L, 2L).inOrder()
    }

    @Test
    fun `making a packing item a to-do puts it after the last to-do`() {
        val order = ItemOrdering.changeType(listOf(10L, 11L, 1L, 2L, 3L), itemId = 2, toTodo = true, todos = TODOS)
        assertThat(order).containsExactly(10L, 11L, 2L, 1L, 3L).inOrder()
    }

    @Test
    fun `making a to-do a packing item puts it before the first packing item`() {
        val order = ItemOrdering.changeType(listOf(10L, 11L, 1L, 2L), itemId = 10, toTodo = false, todos = TODOS)
        assertThat(order).containsExactly(11L, 10L, 1L, 2L).inOrder()
    }

    @Test
    fun `restore and reorder never put a packing item above a to-do`() {
        val restored = ItemOrdering.restore(listOf(10L, 1L), restored = listOf(2L to 0), todos = setOf(10L))
        assertThat(restored).containsExactly(10L, 2L, 1L).inOrder()
        val reordered = ItemOrdering.reorder(listOf(10L, 11L, 1L), desired = listOf(1L, 11L, 10L), todos = TODOS)
        assertThat(reordered).containsExactly(11L, 10L, 1L).inOrder()
    }

    @Test
    fun `every operation keeps to-dos first`() {
        val todos = setOf(10L, 11L, 12L)
        val start = listOf(10L, 11L, 12L, 1L, 2L, 3L)
        val ids = start
        val results = ids.flatMap { item ->
            (ids + listOf<Long?>(null)).map { target -> ItemOrdering.move(start, item, target, setOf(2L, 11L), todos) }
        } + ids.map { ItemOrdering.changeType(start, it, it !in todos, todos) }
        results.forEach { order ->
            assertThat(order.sorted()).isEqualTo(start.sorted())
            val firstPack = order.indexOfFirst { it !in todos }
            assertThat(order.drop(firstPack).none { it in todos }).isTrue()
        }
    }

    private companion object {
        val TODOS = setOf(10L, 11L)

        const val A = 1L
        const val B = 2L
        const val C = 3L
    }
}
