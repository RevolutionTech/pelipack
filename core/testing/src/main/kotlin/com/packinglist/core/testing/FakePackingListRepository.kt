package com.packinglist.core.testing

import com.packinglist.core.data.domain.ItemOrdering
import com.packinglist.core.data.repository.PackingListRepository
import com.packinglist.core.model.ItemPreview
import com.packinglist.core.model.ListItem
import com.packinglist.core.model.ListSummary
import com.packinglist.core.model.NewListItem
import com.packinglist.core.model.PackingList
import com.packinglist.core.model.TripDates
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [PackingListRepository] that follows the same ordering rules as the real one. */
class FakePackingListRepository : PackingListRepository {
    private val lists = MutableStateFlow<Map<Long, PackingList>>(emptyMap())
    private var nextListId = 1L
    private var nextItemId = 1L
    private var tick = 0L

    val current: Map<Long, PackingList> get() = lists.value

    /** Test helper: the text and checked state of a list's items, in global order. */
    fun items(listId: Long): List<ListItem> = lists.value.getValue(listId).items

    override fun observeActiveSummaries(): Flow<List<ListSummary>> = lists.map { all ->
        all.values
            .filter { !it.isArchived }
            .sortedByDescending { it.updatedAt }
            .map { it.toSummary() }
    }

    override fun observeArchivedSummaries(): Flow<List<ListSummary>> = lists.map { all ->
        all.values
            .filter { it.isArchived }
            .sortedByDescending { it.archivedAt }
            .map { it.toSummary() }
    }

    override fun observeList(id: Long): Flow<PackingList?> = lists.map { it[id] }

    override suspend fun getList(id: Long): PackingList? = lists.value[id]

    override suspend fun createList(name: String, items: List<NewListItem>, tripDates: TripDates?): Long {
        val id = nextListId++
        val now = now()
        val listItems =
            items.filter { it.text.isNotBlank() }.mapIndexed { index, item ->
                ListItem(nextItemId++, item.text.trim(), isChecked = false, position = index, quantity = item.quantity)
            }
        lists.update { it + (id to PackingList(id, name.trim(), listItems, true, now, now, null, tripDates)) }
        return id
    }

    override suspend fun setTripDates(id: Long, tripDates: TripDates?) = edit(id) { it.copy(tripDates = tripDates) }

    override suspend fun setItemQuantity(itemId: Long, quantity: Int?) = editItem(itemId) {
        it.copy(quantity = quantity)
    }

    override suspend fun rename(id: Long, name: String) = edit(id) { it.copy(name = name.trim()) }

    override suspend fun setArchived(ids: Set<Long>, archived: Boolean) {
        val at = if (archived) now() else null
        ids.forEach { id -> edit(id) { it.copy(archivedAt = at) } }
    }

    override suspend fun delete(ids: Set<Long>) = lists.update { it - ids }

    override suspend fun duplicate(id: Long, uncheckAll: Boolean): Long {
        val source = lists.value.getValue(id)
        val newId = createList(source.name, source.items.map { NewListItem(it.text, it.quantity) }, source.tripDates)
        if (!uncheckAll) {
            val states = items(newId).zip(source.items).associate { (new, old) -> new.id to old.isChecked }
            setCheckedStates(newId, states)
        }
        return newId
    }

    override suspend fun setCheckedSectionExpanded(id: Long, expanded: Boolean) =
        edit(id, touch = false) { it.copy(checkedSectionExpanded = expanded) }

    override suspend fun insertItems(listId: Long, afterItemId: Long?, texts: List<String>): List<Long> =
        insert(listId, texts) { ids, newIds, checked -> ItemOrdering.insertAfter(ids, newIds, afterItemId, checked) }

    override suspend fun insertItemsBefore(listId: Long, beforeItemId: Long, texts: List<String>): List<Long> =
        insert(listId, texts) { ids, newIds, checked -> ItemOrdering.insertBefore(ids, newIds, beforeItemId, checked) }

    private fun insert(
        listId: Long,
        texts: List<String>,
        place: (List<Long>, List<Long>, Set<Long>) -> List<Long>,
    ): List<Long> {
        val newItems = texts.map { ListItem(nextItemId++, it.trim(), isChecked = false, position = 0) }
        edit(listId) { list ->
            val order = place(list.items.map { it.id }, newItems.map { it.id }, list.items.checkedIds())
            list.copy(items = (list.items + newItems).inOrder(order))
        }
        return newItems.map { it.id }
    }

    override suspend fun updateItemText(itemId: Long, text: String) = editItem(itemId) { it.copy(text = text.trim()) }

    override suspend fun setChecked(itemId: Long, checked: Boolean) = editItem(itemId) { it.copy(isChecked = checked) }

    override suspend fun setCheckedStates(listId: Long, states: Map<Long, Boolean>) = edit(listId) { list ->
        list.copy(items = list.items.map { item -> states[item.id]?.let { item.copy(isChecked = it) } ?: item })
    }

    override suspend fun moveItem(listId: Long, itemId: Long, beforeItemId: Long?) = edit(listId) { list ->
        val order = ItemOrdering.move(list.items.map { it.id }, itemId, beforeItemId, list.items.checkedIds())
        list.copy(items = list.items.inOrder(order))
    }

    override suspend fun setOrder(listId: Long, orderedItemIds: List<Long>) = edit(listId) { list ->
        list.copy(items = list.items.inOrder(ItemOrdering.reorder(list.items.map { it.id }, orderedItemIds)))
    }

    override suspend fun deleteItems(listId: Long, itemIds: Set<Long>) = edit(listId) { list ->
        list.copy(items = list.items.filter { it.id !in itemIds }.renumbered())
    }

    override suspend fun restoreItems(listId: Long, items: List<ListItem>) = edit(listId) { list ->
        val existing = list.items.map { it.id }.toSet()
        val toRestore = items.filter { it.id !in existing }
        val order = ItemOrdering.restore(list.items.map { it.id }, toRestore.map { it.id to it.position })
        list.copy(items = (list.items + toRestore).inOrder(order))
    }

    private fun edit(id: Long, touch: Boolean = true, transform: (PackingList) -> PackingList) {
        lists.update { all ->
            val list = all[id] ?: return@update all
            val updated = transform(list).let { if (touch) it.copy(updatedAt = now()) else it }
            all + (id to updated)
        }
    }

    private fun editItem(itemId: Long, transform: (ListItem) -> ListItem) {
        val listId =
            lists.value.values
                .firstOrNull { list -> list.items.any { it.id == itemId } }
                ?.id ?: return
        edit(listId) { list -> list.copy(items = list.items.map { if (it.id == itemId) transform(it) else it }) }
    }

    private fun now(): Instant = Instant.ofEpochSecond(tick++)
}

private fun List<ListItem>.checkedIds() = filter { it.isChecked }.map { it.id }.toSet()

private fun List<ListItem>.inOrder(order: List<Long>): List<ListItem> {
    val byId = associateBy { it.id }
    return order.mapIndexed { index, id -> byId.getValue(id).copy(position = index) }
}

private fun List<ListItem>.renumbered() = mapIndexed { index, item -> item.copy(position = index) }

private fun PackingList.toSummary() = ListSummary(
    id = id,
    name = name,
    checkedCount = items.count { it.isChecked },
    totalCount = items.size,
    previewItems = items.filter { !it.isChecked }.take(3).map { ItemPreview(it.text, it.quantity) },
    updatedAt = updatedAt,
    archivedAt = archivedAt,
    tripDates = tripDates,
)
