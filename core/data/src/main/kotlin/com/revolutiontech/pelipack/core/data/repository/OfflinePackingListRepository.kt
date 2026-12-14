package com.revolutiontech.pelipack.core.data.repository

import com.revolutiontech.pelipack.core.data.domain.ItemOrdering
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.database.dao.PackingListDao
import com.revolutiontech.pelipack.core.database.model.ItemTypeCode
import com.revolutiontech.pelipack.core.database.model.ListItemEntity
import com.revolutiontech.pelipack.core.database.model.ListWithItems
import com.revolutiontech.pelipack.core.database.model.PackingListEntity
import com.revolutiontech.pelipack.core.model.ItemPreview
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.ListItem
import com.revolutiontech.pelipack.core.model.ListSummary
import com.revolutiontech.pelipack.core.model.NewListItem
import com.revolutiontech.pelipack.core.model.PackingList
import com.revolutiontech.pelipack.core.model.QuantityLimits
import com.revolutiontech.pelipack.core.model.TripDates
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val PREVIEW_ITEM_COUNT = 3

internal class OfflinePackingListRepository @Inject constructor(
    private val dao: PackingListDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : PackingListRepository {
    override fun observeActiveSummaries(): Flow<List<ListSummary>> =
        dao.observeActive().map { lists -> lists.map { it.toSummary() } }

    override fun observeArchivedSummaries(): Flow<List<ListSummary>> =
        dao.observeArchived().map { lists -> lists.map { it.toSummary() } }

    override fun observeList(id: Long): Flow<PackingList?> = dao.observeList(id).map { it?.toModel() }

    override suspend fun getList(id: Long): PackingList? = dao.getList(id)?.toModel()

    override suspend fun createList(name: String, items: List<NewListItem>, tripDates: TripDates?): Long = transaction {
        val now = clock.millis()
        val id = dao.insertList(
            PackingListEntity(
                name = name.normalizedName(),
                createdAt = now,
                updatedAt = now,
                tripStart = tripDates?.start?.toEpochDay(),
                tripEnd = tripDates?.end?.toEpochDay(),
            ),
        )
        dao.insertItems(
            items.map { it.copy(text = it.text.normalizedItem()) }
                .filter { it.text.isNotEmpty() }
                // To-dos first (product spec TD-2); a stable sort keeps the given order within each type.
                .sortedBy { it.type != ItemType.TODO }
                .mapIndexed { index, item ->
                    ListItemEntity(
                        listId = id,
                        text = item.text,
                        position = index,
                        quantity = item.quantity?.takeIf { item.type == ItemType.PACK }?.let(QuantityLimits::clamp),
                        type = item.type.code,
                    )
                },
        )
        id
    }

    override suspend fun setTripDates(id: Long, tripDates: TripDates?) =
        dao.setTripDates(id, tripDates?.start?.toEpochDay(), tripDates?.end?.toEpochDay(), clock.millis())

    override suspend fun rename(id: Long, name: String) = dao.rename(id, name.normalizedName(), clock.millis())

    override suspend fun setArchived(ids: Set<Long>, archived: Boolean) {
        val now = clock.millis()
        dao.setArchivedAt(ids, if (archived) now else null, now)
    }

    override suspend fun delete(ids: Set<Long>) = dao.delete(ids)

    override suspend fun duplicate(id: Long, uncheckAll: Boolean): Long = transaction {
        val source = checkNotNull(dao.getList(id)) { "List $id does not exist" }
        val now = clock.millis()
        val newId = dao.insertList(
            source.list.copy(id = 0, createdAt = now, updatedAt = now, archivedAt = null, checkedExpanded = true),
        )
        dao.insertItems(
            source.items.sortedBy { it.position }.mapIndexed { index, item ->
                ListItemEntity(
                    listId = newId,
                    text = item.text,
                    isChecked = item.isChecked && !uncheckAll,
                    position = index,
                    quantity = item.quantity,
                    type = item.type,
                )
            },
        )
        newId
    }

    override suspend fun setCheckedSectionExpanded(id: Long, expanded: Boolean) = dao.setCheckedExpanded(id, expanded)

    override suspend fun insertItems(listId: Long, afterItemId: Long?, texts: List<String>, type: ItemType) =
        insert(listId, texts, type) { ids, newIds, checked, todos ->
            ItemOrdering.insertAfter(ids, newIds, afterItemId, checked, todos)
        }

    override suspend fun insertItemsBefore(listId: Long, beforeItemId: Long, texts: List<String>, type: ItemType) =
        insert(listId, texts, type) { ids, newIds, checked, todos ->
            ItemOrdering.insertBefore(ids, newIds, beforeItemId, checked, todos)
        }

    /** Adds items, then writes the order [place] computes from (current IDs, new IDs, checked IDs, to-do IDs). */
    private suspend fun insert(
        listId: Long,
        texts: List<String>,
        type: ItemType,
        place: (List<Long>, List<Long>, Set<Long>, Set<Long>) -> List<Long>,
    ): List<Long> = transaction {
        val items = dao.getItems(listId)
        val newIds = dao.insertItems(
            texts.map {
                ListItemEntity(listId = listId, text = it.normalizedItem(), position = items.size, type = type.code)
            },
        )
        val todos = items.todoIds() + if (type == ItemType.TODO) newIds else emptyList()
        writeOrder(place(items.map { it.id }, newIds, items.checkedIds(), todos))
        dao.touch(listId, clock.millis())
        newIds
    }

    override suspend fun setItemType(itemId: Long, type: ItemType) = transaction {
        val listId = dao.listIdOf(itemId) ?: return@transaction
        val items = dao.getItems(listId)
        dao.setType(itemId, type.code)
        writeOrder(ItemOrdering.changeType(items.map { it.id }, itemId, type == ItemType.TODO, items.todoIds()))
        dao.touch(listId, clock.millis())
    }

    override suspend fun updateItemText(itemId: Long, text: String) = transaction {
        val listId = dao.listIdOf(itemId) ?: return@transaction
        dao.updateItemText(itemId, text.normalizedItem())
        dao.touch(listId, clock.millis())
    }

    override suspend fun setChecked(itemId: Long, checked: Boolean) = transaction {
        val listId = dao.listIdOf(itemId) ?: return@transaction
        dao.setChecked(itemId, checked)
        dao.touch(listId, clock.millis())
    }

    override suspend fun setItemQuantity(itemId: Long, quantity: Int?) = transaction {
        val listId = dao.listIdOf(itemId) ?: return@transaction
        dao.setQuantity(itemId, quantity?.let(QuantityLimits::clamp))
        dao.touch(listId, clock.millis())
    }

    override suspend fun setCheckedStates(listId: Long, states: Map<Long, Boolean>) = transaction {
        states.forEach { (id, checked) -> dao.setChecked(id, checked) }
        dao.touch(listId, clock.millis())
    }

    override suspend fun moveItem(listId: Long, itemId: Long, beforeItemId: Long?) = transaction {
        val items = dao.getItems(listId)
        writeOrder(ItemOrdering.move(items.map { it.id }, itemId, beforeItemId, items.checkedIds(), items.todoIds()))
        dao.touch(listId, clock.millis())
    }

    override suspend fun setOrder(listId: Long, orderedItemIds: List<Long>) = transaction {
        val items = dao.getItems(listId)
        writeOrder(ItemOrdering.reorder(items.map { it.id }, orderedItemIds, items.todoIds()))
        dao.touch(listId, clock.millis())
    }

    override suspend fun deleteItems(listId: Long, itemIds: Set<Long>) = transaction {
        dao.deleteItems(itemIds)
        val remaining = dao.getItems(listId)
        writeOrder(ItemOrdering.normalize(remaining.map { it.id }, remaining.todoIds()))
        dao.touch(listId, clock.millis())
    }

    override suspend fun restoreItems(listId: Long, items: List<ListItem>) = transaction {
        if (dao.getList(listId) == null) return@transaction
        val existing = dao.getItems(listId)
        val existingIds = existing.map { it.id }.toSet()
        val toRestore = items.filter { it.id !in existingIds }
        dao.insertItems(
            toRestore.map {
                ListItemEntity(
                    id = it.id,
                    listId = listId,
                    text = it.text,
                    isChecked = it.isChecked,
                    position = it.position,
                    quantity = it.quantity,
                    type = it.type.code,
                )
            },
        )
        val todos = existing.todoIds() + toRestore.filter { it.type == ItemType.TODO }.map { it.id }
        writeOrder(ItemOrdering.restore(existing.map { it.id }, toRestore.map { it.id to it.position }, todos))
        dao.touch(listId, clock.millis())
    }

    private suspend fun writeOrder(order: List<Long>) {
        order.forEachIndexed { index, id -> dao.setPosition(id, index) }
    }
}

private fun List<ListItemEntity>.checkedIds(): Set<Long> = filter { it.isChecked }.map { it.id }.toSet()

private fun List<ListItemEntity>.todoIds(): Set<Long> = filter { it.type == ItemTypeCode.TODO }.map { it.id }.toSet()

internal val ItemType.code: String get() = if (this == ItemType.TODO) ItemTypeCode.TODO else ItemTypeCode.PACK

/** Unknown codes read as packing items, so a bad row never crashes the app. */
internal fun itemTypeOf(code: String): ItemType = if (code == ItemTypeCode.TODO) ItemType.TODO else ItemType.PACK

private fun ListWithItems.toModel() = PackingList(
    id = list.id,
    name = list.name,
    items = items.sortedBy { it.position }.map { it.toModel() },
    checkedSectionExpanded = list.checkedExpanded,
    createdAt = Instant.ofEpochMilli(list.createdAt),
    updatedAt = Instant.ofEpochMilli(list.updatedAt),
    archivedAt = list.archivedAt?.let(Instant::ofEpochMilli),
    tripDates = list.tripDates(),
)

private fun ListItemEntity.toModel(): ListItem {
    val itemType = itemTypeOf(type)
    val quantity = quantity?.takeIf { it in QuantityLimits.range && itemType == ItemType.PACK }
    return ListItem(id, text, isChecked, position, quantity, itemType)
}

/** Dates stored as epoch days. A half-set or reversed pair reads as no dates rather than crashing. */
private fun PackingListEntity.tripDates(): TripDates? {
    val start = tripStart ?: return null
    val end = tripEnd ?: return null
    return if (end >= start) TripDates(LocalDate.ofEpochDay(start), LocalDate.ofEpochDay(end)) else null
}

private fun ListWithItems.toSummary(): ListSummary {
    // Progress and the preview cover to-dos and packing items; to-dos come first in the order (TD-11).
    val sorted = items.sortedBy { it.position }
    return ListSummary(
        id = list.id,
        name = list.name,
        checkedCount = sorted.count { it.isChecked },
        totalCount = sorted.size,
        previewItems = sorted.filter { !it.isChecked && it.text.isNotBlank() }
            .take(PREVIEW_ITEM_COUNT)
            .map { item -> item.toModel().let { ItemPreview(it.text, it.quantity) } },
        updatedAt = Instant.ofEpochMilli(list.updatedAt),
        archivedAt = list.archivedAt?.let(Instant::ofEpochMilli),
        tripDates = list.tripDates(),
    )
}
