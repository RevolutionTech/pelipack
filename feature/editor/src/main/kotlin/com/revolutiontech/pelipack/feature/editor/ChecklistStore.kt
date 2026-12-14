package com.revolutiontech.pelipack.feature.editor

import com.revolutiontech.pelipack.core.data.repository.PackingListRepository
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.ListItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TemplateItem
import com.revolutiontech.pelipack.core.model.TripDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the editor shows: a list, or a template (which has no checked state). */
internal data class Checklist(
    val title: String,
    val items: List<ChecklistItem>,
    val isArchived: Boolean,
    val checkedSectionExpanded: Boolean,
    /** Lists only (product spec Q-9). */
    val tripDates: TripDates? = null,
)

/** A list item's quantity is always [QuantityRule.Fixed], so one type serves both editors. */
internal data class ChecklistItem(
    val id: Long,
    val text: String,
    val isChecked: Boolean,
    val position: Int,
    val quantity: QuantityRule? = null,
    val type: ItemType = ItemType.PACK,
)

/**
 * Adapts a list or a template to one interface, so a single editor implements the Keep-style
 * interactions for both (product spec T-4).
 */
internal interface ChecklistStore {
    fun observe(): Flow<Checklist?>

    suspend fun rename(name: String)

    suspend fun insertItems(afterItemId: Long?, texts: List<String>, type: ItemType = ItemType.PACK): List<Long>

    suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>, type: ItemType = ItemType.PACK): List<Long>

    /** Also drops a to-do's quantity and moves the item into its new section (product spec TD-4). */
    suspend fun setItemType(itemId: Long, type: ItemType)

    suspend fun updateItemText(itemId: Long, text: String)

    suspend fun setChecked(itemId: Long, checked: Boolean)

    suspend fun setCheckedStates(states: Map<Long, Boolean>)

    suspend fun moveItem(itemId: Long, beforeItemId: Long?)

    suspend fun setOrder(orderedItemIds: List<Long>)

    suspend fun deleteItems(itemIds: Set<Long>)

    suspend fun restoreItems(items: List<ChecklistItem>)

    suspend fun setCheckedSectionExpanded(expanded: Boolean)

    suspend fun setQuantity(itemId: Long, quantity: QuantityRule?)

    /** Lists only; never changes items (product spec Q-9a). */
    suspend fun setTripDates(tripDates: TripDates?)
}

internal class ListChecklistStore(private val listId: Long, private val repository: PackingListRepository) :
    ChecklistStore {
    override fun observe() = repository.observeList(listId).map { list ->
        list?.let {
            Checklist(
                title = it.name,
                items = it.items.map { item ->
                    ChecklistItem(
                        id = item.id,
                        text = item.text,
                        isChecked = item.isChecked,
                        position = item.position,
                        quantity = item.quantity?.let(QuantityRule::Fixed),
                        type = item.type,
                    )
                },
                isArchived = it.isArchived,
                checkedSectionExpanded = it.checkedSectionExpanded,
                tripDates = it.tripDates,
            )
        }
    }

    override suspend fun rename(name: String) = repository.rename(listId, name)

    override suspend fun insertItems(afterItemId: Long?, texts: List<String>, type: ItemType) =
        repository.insertItems(listId, afterItemId, texts, type)

    override suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>, type: ItemType) =
        repository.insertItemsBefore(listId, beforeItemId, texts, type)

    override suspend fun setItemType(itemId: Long, type: ItemType) = repository.setItemType(itemId, type)

    override suspend fun updateItemText(itemId: Long, text: String) = repository.updateItemText(itemId, text)

    override suspend fun setChecked(itemId: Long, checked: Boolean) = repository.setChecked(itemId, checked)

    override suspend fun setCheckedStates(states: Map<Long, Boolean>) = repository.setCheckedStates(listId, states)

    override suspend fun moveItem(itemId: Long, beforeItemId: Long?) = repository.moveItem(listId, itemId, beforeItemId)

    override suspend fun setOrder(orderedItemIds: List<Long>) = repository.setOrder(listId, orderedItemIds)

    override suspend fun deleteItems(itemIds: Set<Long>) = repository.deleteItems(listId, itemIds)

    override suspend fun restoreItems(items: List<ChecklistItem>) = repository.restoreItems(
        listId,
        items.map { ListItem(it.id, it.text, it.isChecked, it.position, it.quantity?.value, it.type) },
    )

    override suspend fun setCheckedSectionExpanded(expanded: Boolean) =
        repository.setCheckedSectionExpanded(listId, expanded)

    /** Lists keep a plain number, so a rule is stored as its value. */
    override suspend fun setQuantity(itemId: Long, quantity: QuantityRule?) =
        repository.setItemQuantity(itemId, quantity?.value)

    override suspend fun setTripDates(tripDates: TripDates?) = repository.setTripDates(listId, tripDates)
}

internal class TemplateChecklistStore(private val templateId: Long, private val repository: TemplateRepository) :
    ChecklistStore {
    override fun observe() = repository.observeTemplate(templateId).map { template ->
        template?.let {
            Checklist(
                title = it.name,
                items = it.items.map { item ->
                    ChecklistItem(item.id, item.text, isChecked = false, item.position, item.quantity, item.type)
                },
                isArchived = false,
                checkedSectionExpanded = false,
            )
        }
    }

    override suspend fun rename(name: String) = repository.rename(templateId, name)

    override suspend fun insertItems(afterItemId: Long?, texts: List<String>, type: ItemType) =
        repository.insertItems(templateId, afterItemId, texts, type)

    override suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>, type: ItemType) =
        repository.insertItemsBefore(templateId, beforeItemId, texts, type)

    override suspend fun setItemType(itemId: Long, type: ItemType) = repository.setItemType(itemId, type)

    override suspend fun updateItemText(itemId: Long, text: String) = repository.updateItemText(itemId, text)

    override suspend fun setChecked(itemId: Long, checked: Boolean) = Unit

    override suspend fun setCheckedStates(states: Map<Long, Boolean>) = Unit

    override suspend fun moveItem(itemId: Long, beforeItemId: Long?) =
        repository.moveItem(templateId, itemId, beforeItemId)

    override suspend fun setOrder(orderedItemIds: List<Long>) = repository.setOrder(templateId, orderedItemIds)

    override suspend fun deleteItems(itemIds: Set<Long>) = repository.deleteItems(templateId, itemIds)

    override suspend fun restoreItems(items: List<ChecklistItem>) = repository.restoreItems(
        templateId,
        items.map {
            TemplateItem(it.id, it.text, it.position, it.quantity, it.type)
        },
    )

    override suspend fun setCheckedSectionExpanded(expanded: Boolean) = Unit

    override suspend fun setQuantity(itemId: Long, quantity: QuantityRule?) =
        repository.setItemQuantity(itemId, quantity)

    override suspend fun setTripDates(tripDates: TripDates?) = Unit
}
