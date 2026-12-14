package com.packinglist.feature.editor

import com.packinglist.core.data.repository.PackingListRepository
import com.packinglist.core.data.repository.TemplateRepository
import com.packinglist.core.model.ListItem
import com.packinglist.core.model.TemplateItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the editor shows: a list, or a template (which has no checked state). */
internal data class Checklist(
    val title: String,
    val items: List<ChecklistItem>,
    val isArchived: Boolean,
    val checkedSectionExpanded: Boolean,
)

internal data class ChecklistItem(val id: Long, val text: String, val isChecked: Boolean, val position: Int)

/**
 * Adapts a list or a template to one interface, so a single editor implements the Keep-style
 * interactions for both (product spec T-4).
 */
internal interface ChecklistStore {
    fun observe(): Flow<Checklist?>

    suspend fun rename(name: String)

    suspend fun insertItems(afterItemId: Long?, texts: List<String>): List<Long>

    suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>): List<Long>

    suspend fun updateItemText(itemId: Long, text: String)

    suspend fun setChecked(itemId: Long, checked: Boolean)

    suspend fun setCheckedStates(states: Map<Long, Boolean>)

    suspend fun moveItem(itemId: Long, beforeItemId: Long?)

    suspend fun setOrder(orderedItemIds: List<Long>)

    suspend fun deleteItems(itemIds: Set<Long>)

    suspend fun restoreItems(items: List<ChecklistItem>)

    suspend fun setCheckedSectionExpanded(expanded: Boolean)
}

internal class ListChecklistStore(private val listId: Long, private val repository: PackingListRepository) :
    ChecklistStore {
    override fun observe() = repository.observeList(listId).map { list ->
        list?.let {
            Checklist(
                title = it.name,
                items = it.items.map { item -> ChecklistItem(item.id, item.text, item.isChecked, item.position) },
                isArchived = it.isArchived,
                checkedSectionExpanded = it.checkedSectionExpanded,
            )
        }
    }

    override suspend fun rename(name: String) = repository.rename(listId, name)

    override suspend fun insertItems(afterItemId: Long?, texts: List<String>) =
        repository.insertItems(listId, afterItemId, texts)

    override suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>) =
        repository.insertItemsBefore(listId, beforeItemId, texts)

    override suspend fun updateItemText(itemId: Long, text: String) = repository.updateItemText(itemId, text)

    override suspend fun setChecked(itemId: Long, checked: Boolean) = repository.setChecked(itemId, checked)

    override suspend fun setCheckedStates(states: Map<Long, Boolean>) = repository.setCheckedStates(listId, states)

    override suspend fun moveItem(itemId: Long, beforeItemId: Long?) = repository.moveItem(listId, itemId, beforeItemId)

    override suspend fun setOrder(orderedItemIds: List<Long>) = repository.setOrder(listId, orderedItemIds)

    override suspend fun deleteItems(itemIds: Set<Long>) = repository.deleteItems(listId, itemIds)

    override suspend fun restoreItems(items: List<ChecklistItem>) =
        repository.restoreItems(listId, items.map { ListItem(it.id, it.text, it.isChecked, it.position) })

    override suspend fun setCheckedSectionExpanded(expanded: Boolean) =
        repository.setCheckedSectionExpanded(listId, expanded)
}

internal class TemplateChecklistStore(private val templateId: Long, private val repository: TemplateRepository) :
    ChecklistStore {
    override fun observe() = repository.observeTemplate(templateId).map { template ->
        template?.let {
            Checklist(
                title = it.name,
                items = it.items.map { item -> ChecklistItem(item.id, item.text, isChecked = false, item.position) },
                isArchived = false,
                checkedSectionExpanded = false,
            )
        }
    }

    override suspend fun rename(name: String) = repository.rename(templateId, name)

    override suspend fun insertItems(afterItemId: Long?, texts: List<String>) =
        repository.insertItems(templateId, afterItemId, texts)

    override suspend fun insertItemsBefore(beforeItemId: Long, texts: List<String>) =
        repository.insertItemsBefore(templateId, beforeItemId, texts)

    override suspend fun updateItemText(itemId: Long, text: String) = repository.updateItemText(itemId, text)

    override suspend fun setChecked(itemId: Long, checked: Boolean) = Unit

    override suspend fun setCheckedStates(states: Map<Long, Boolean>) = Unit

    override suspend fun moveItem(itemId: Long, beforeItemId: Long?) =
        repository.moveItem(templateId, itemId, beforeItemId)

    override suspend fun setOrder(orderedItemIds: List<Long>) = repository.setOrder(templateId, orderedItemIds)

    override suspend fun deleteItems(itemIds: Set<Long>) = repository.deleteItems(templateId, itemIds)

    override suspend fun restoreItems(items: List<ChecklistItem>) =
        repository.restoreItems(templateId, items.map { TemplateItem(it.id, it.text, it.position) })

    override suspend fun setCheckedSectionExpanded(expanded: Boolean) = Unit
}
