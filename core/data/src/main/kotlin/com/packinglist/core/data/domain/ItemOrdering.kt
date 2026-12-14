package com.packinglist.core.data.domain

/**
 * Pure functions for the single global item order (technical spec §6.1).
 *
 * A list's items, checked and unchecked, share one order. The editor shows unchecked and checked
 * items as two sections, each sorted by that order. Checking never changes the order, so an
 * unchecked item returns exactly to where it was. Templates use the same functions with an empty
 * [checked] set.
 */
object ItemOrdering {
    /**
     * Moves [itemId] directly before [beforeId]. When [beforeId] is null (or unknown) the item goes
     * directly after the last item that is not in [checked].
     */
    fun move(order: List<Long>, itemId: Long, beforeId: Long?, checked: Set<Long> = emptySet()): List<Long> {
        if (itemId !in order || beforeId == itemId) return order
        val rest = order.filter { it != itemId }.toMutableList()
        val index = beforeId?.let(rest::indexOf)?.takeIf { it >= 0 } ?: endOfUnchecked(rest, checked)
        rest.add(index, itemId)
        return rest
    }

    /**
     * Inserts [newIds] directly after [afterId]. When [afterId] is null (or unknown) they go
     * directly after the last item that is not in [checked].
     */
    fun insertAfter(
        order: List<Long>,
        newIds: List<Long>,
        afterId: Long?,
        checked: Set<Long> = emptySet(),
    ): List<Long> {
        val base = order.filter { it !in newIds }
        val index = afterId?.let(base::indexOf)?.takeIf { it >= 0 }?.plus(1) ?: endOfUnchecked(base, checked)
        return base.toMutableList().apply { addAll(index, newIds) }
    }

    /**
     * Inserts [newIds] directly before [beforeId], e.g. Enter at the start of an item (E-11). When
     * [beforeId] is unknown they go directly after the last item that is not in [checked].
     */
    fun insertBefore(
        order: List<Long>,
        newIds: List<Long>,
        beforeId: Long,
        checked: Set<Long> = emptySet(),
    ): List<Long> {
        val base = order.filter { it !in newIds }
        val index = base.indexOf(beforeId).takeIf { it >= 0 } ?: endOfUnchecked(base, checked)
        return base.toMutableList().apply { addAll(index, newIds) }
    }

    /**
     * Puts previously removed items back at the positions they had, lowest position first, so an
     * undone delete restores the exact previous order.
     */
    fun restore(order: List<Long>, restored: List<Pair<Long, Int>>): List<Long> {
        val result = order.filter { id -> restored.none { it.first == id } }.toMutableList()
        restored.sortedBy { it.second }.forEach { (id, position) ->
            result.add(position.coerceIn(0, result.size), id)
        }
        return result
    }

    /**
     * Applies [desired] as the new order. Items missing from [desired] keep their relative order
     * after it; unknown IDs in [desired] are ignored.
     */
    fun reorder(order: List<Long>, desired: List<Long>): List<Long> {
        val known = order.toSet()
        val head = desired.filter { it in known }.distinct()
        return head + order.filter { it !in head }
    }

    private fun endOfUnchecked(order: List<Long>, checked: Set<Long>): Int = order.indexOfLast { it !in checked } + 1
}
