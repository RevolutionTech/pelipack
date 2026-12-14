package com.revolutiontech.pelipack.core.data.domain

/**
 * Pure functions for the single global item order (technical spec §6.1).
 *
 * A list's items, checked and unchecked, share one order. The editor shows unchecked and checked
 * items as two sections, each sorted by that order. Checking never changes the order, so an
 * unchecked item returns exactly to where it was. Templates use the same functions with an empty
 * [checked] set.
 *
 * To-dos (product spec §4.7) always come before packing items: every function returns an order in
 * which all IDs in `todos` precede all other IDs, and moves and inserts stay within the item's own
 * type. `todos` holds the to-do IDs, new ones included.
 */
object ItemOrdering {
    /**
     * Moves [itemId] directly before [beforeId]. When [beforeId] is null, unknown or of the other
     * type, the item goes directly after the last unchecked item of its own type.
     */
    fun move(
        order: List<Long>,
        itemId: Long,
        beforeId: Long?,
        checked: Set<Long> = emptySet(),
        todos: Set<Long> = emptySet(),
    ): List<Long> {
        if (itemId !in order || beforeId == itemId) return normalize(order, todos)
        val rest = order.filter { it != itemId }.toMutableList()
        val sameType = beforeId?.takeIf { (it in todos) == (itemId in todos) }
        val index = sameType?.let(rest::indexOf)?.takeIf { it >= 0 }
            ?: endOfUnchecked(rest, checked, todos, isTodo = itemId in todos)
        rest.add(index, itemId)
        return normalize(rest, todos)
    }

    /**
     * Inserts [newIds] directly after [afterId]. When [afterId] is null, unknown or of the other
     * type, they go directly after the last unchecked item of their type.
     */
    fun insertAfter(
        order: List<Long>,
        newIds: List<Long>,
        afterId: Long?,
        checked: Set<Long> = emptySet(),
        todos: Set<Long> = emptySet(),
    ): List<Long> {
        val base = order.filter { it !in newIds }
        val isTodo = newIds.firstOrNull() in todos
        val index = afterId?.takeIf { (it in todos) == isTodo }?.let(base::indexOf)?.takeIf { it >= 0 }?.plus(1)
            ?: endOfUnchecked(base, checked, todos, isTodo)
        return normalize(base.toMutableList().apply { addAll(index, newIds) }, todos)
    }

    /**
     * Inserts [newIds] directly before [beforeId], e.g. Enter at the start of an item (E-11). When
     * [beforeId] is unknown or of the other type they go directly after the last unchecked item of
     * their type.
     */
    fun insertBefore(
        order: List<Long>,
        newIds: List<Long>,
        beforeId: Long,
        checked: Set<Long> = emptySet(),
        todos: Set<Long> = emptySet(),
    ): List<Long> {
        val base = order.filter { it !in newIds }
        val isTodo = newIds.firstOrNull() in todos
        val index = beforeId.takeIf { (it in todos) == isTodo }?.let(base::indexOf)?.takeIf { it >= 0 }
            ?: endOfUnchecked(base, checked, todos, isTodo)
        return normalize(base.toMutableList().apply { addAll(index, newIds) }, todos)
    }

    /**
     * Puts previously removed items back at the positions they had, lowest position first, so an
     * undone delete restores the exact previous order.
     */
    fun restore(order: List<Long>, restored: List<Pair<Long, Int>>, todos: Set<Long> = emptySet()): List<Long> {
        val result = order.filter { id -> restored.none { it.first == id } }.toMutableList()
        restored.sortedBy { it.second }.forEach { (id, position) ->
            result.add(position.coerceIn(0, result.size), id)
        }
        return normalize(result, todos)
    }

    /**
     * Applies [desired] as the new order. Items missing from [desired] keep their relative order
     * after it; unknown IDs in [desired] are ignored.
     */
    fun reorder(order: List<Long>, desired: List<Long>, todos: Set<Long> = emptySet()): List<Long> {
        val known = order.toSet()
        val head = desired.filter { it in known }.distinct()
        return normalize(head + order.filter { it !in head }, todos)
    }

    /**
     * The order after [itemId] changes type (product spec TD-4). [todos] are the to-do IDs before
     * the change. A new to-do goes after the last to-do; a new packing item goes before the first
     * packing item, so it stays next to the boundary it crossed.
     */
    fun changeType(order: List<Long>, itemId: Long, toTodo: Boolean, todos: Set<Long>): List<Long> {
        if (itemId !in order) return normalize(order, todos)
        val newTodos = if (toTodo) todos + itemId else todos - itemId
        val rest = order.filter { it != itemId }
        val todoCount = rest.count { it in newTodos }
        return normalize(rest.toMutableList().apply { add(todoCount, itemId) }, newTodos)
    }

    /** To-dos first, each type keeping its relative order. Every result above goes through this. */
    fun normalize(order: List<Long>, todos: Set<Long>): List<Long> =
        if (todos.isEmpty()) order else order.filter { it in todos } + order.filter { it !in todos }

    /** Just after the last unchecked item of the given type, or at the start of that type's items. */
    private fun endOfUnchecked(order: List<Long>, checked: Set<Long>, todos: Set<Long>, isTodo: Boolean): Int {
        val lastUnchecked = order.indexOfLast { it !in checked && (it in todos) == isTodo }
        if (lastUnchecked >= 0) return lastUnchecked + 1
        return if (isTodo) 0 else order.count { it in todos }
    }
}
