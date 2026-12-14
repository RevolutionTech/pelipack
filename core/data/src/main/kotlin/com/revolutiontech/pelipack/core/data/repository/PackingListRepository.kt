package com.revolutiontech.pelipack.core.data.repository

import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.ListItem
import com.revolutiontech.pelipack.core.model.ListSummary
import com.revolutiontech.pelipack.core.model.NewListItem
import com.revolutiontech.pelipack.core.model.PackingList
import com.revolutiontech.pelipack.core.model.TripDates
import kotlinx.coroutines.flow.Flow

/** Packing lists and their items. Every write that touches a list bumps its updated time. */
interface PackingListRepository {
    fun observeActiveSummaries(): Flow<List<ListSummary>>

    fun observeArchivedSummaries(): Flow<List<ListSummary>>

    fun observeList(id: Long): Flow<PackingList?>

    suspend fun getList(id: Long): PackingList?

    /** Creates a list in one transaction (product spec N-10). Blank items are skipped. */
    suspend fun createList(name: String, items: List<NewListItem>, tripDates: TripDates?): Long

    /** Creates a list of items without quantities or dates. */
    suspend fun createList(name: String, itemTexts: List<String>): Long =
        createList(name, itemTexts.map { NewListItem(it) }, tripDates = null)

    /** Changes the list's dates. Never changes its items (product spec QD-5, Q-9a). */
    suspend fun setTripDates(id: Long, tripDates: TripDates?)

    suspend fun rename(id: Long, name: String)

    suspend fun setArchived(ids: Set<Long>, archived: Boolean)

    suspend fun delete(ids: Set<Long>)

    /** Copies a list, with its quantities and dates, as a new active list. */
    suspend fun duplicate(id: Long, uncheckAll: Boolean = true): Long

    suspend fun setCheckedSectionExpanded(id: Long, expanded: Boolean)

    /**
     * Inserts items of [type] after [afterItemId], or after the last unchecked item of that type when
     * null. Returns new IDs in order.
     */
    suspend fun insertItems(
        listId: Long,
        afterItemId: Long?,
        texts: List<String>,
        type: ItemType = ItemType.PACK,
    ): List<Long>

    /** Inserts items of [type] directly before [beforeItemId]. Returns new IDs in order. */
    suspend fun insertItemsBefore(
        listId: Long,
        beforeItemId: Long,
        texts: List<String>,
        type: ItemType = ItemType.PACK,
    ): List<Long>

    /**
     * Makes an item a to-do or a packing item (product spec TD-4). A new to-do goes after the last
     * to-do and loses its quantity; a new packing item goes before the first packing item.
     */
    suspend fun setItemType(itemId: Long, type: ItemType)

    suspend fun updateItemText(itemId: Long, text: String)

    suspend fun setChecked(itemId: Long, checked: Boolean)

    /** Sets an item's quantity, or removes it with null (product spec Q-2). */
    suspend fun setItemQuantity(itemId: Long, quantity: Int?)

    suspend fun setCheckedStates(listId: Long, states: Map<Long, Boolean>)

    /** Moves [itemId] directly before [beforeItemId], or after the last unchecked item when null. */
    suspend fun moveItem(listId: Long, itemId: Long, beforeItemId: Long?)

    /** Writes a full order (used by undo/redo of moves). */
    suspend fun setOrder(listId: Long, orderedItemIds: List<Long>)

    suspend fun deleteItems(listId: Long, itemIds: Set<Long>)

    /** Re-inserts deleted items with their IDs, text, checked state, quantity and positions (undo). */
    suspend fun restoreItems(listId: Long, items: List<ListItem>)
}
