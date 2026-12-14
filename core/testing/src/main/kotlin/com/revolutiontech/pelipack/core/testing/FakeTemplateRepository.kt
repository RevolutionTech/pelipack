package com.revolutiontech.pelipack.core.testing

import com.revolutiontech.pelipack.core.data.domain.ItemOrdering
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.Template
import com.revolutiontech.pelipack.core.model.TemplateItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory [TemplateRepository] that follows the same ordering rules as the real one. */
class FakeTemplateRepository : TemplateRepository {
    private val templates = MutableStateFlow<List<Template>>(emptyList())
    private var nextTemplateId = 1L
    private var nextItemId = 1_000L

    val current: List<Template> get() = templates.value

    override fun observeTemplates(): Flow<List<Template>> = templates

    override suspend fun getTemplates(): List<Template> = templates.value

    override fun observeTemplate(id: Long): Flow<Template?> = templates.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun createWithItems(name: String, items: List<NewTemplateItem>): Long {
        val id = nextTemplateId++
        val templateItems =
            items.filter { it.text.isNotBlank() }.sortedBy { it.type != ItemType.TODO }.mapIndexed { index, item ->
                TemplateItem(
                    nextItemId++,
                    item.text.trim(),
                    index,
                    item.quantity.takeIf { item.type == ItemType.PACK },
                    item.type,
                )
            }
        templates.update { it + Template(id, name.trim(), it.size, templateItems) }
        return id
    }

    override suspend fun rename(id: Long, name: String) = edit(id) { it.copy(name = name.trim()) }

    override suspend fun move(id: Long, beforeTemplateId: Long?) = templates.update { all ->
        val order = ItemOrdering.move(all.map { it.id }, id, beforeTemplateId)
        order.mapIndexed { index, templateId -> all.first { it.id == templateId }.copy(position = index) }
    }

    override suspend fun duplicate(id: Long): Long {
        val source = templates.value.first { it.id == id }
        return createWithItems(source.name, source.items.map { NewTemplateItem(it.text, it.quantity, it.type) })
    }

    override suspend fun delete(id: Long) = templates.update { all ->
        all.filter { it.id != id }.mapIndexed { index, template -> template.copy(position = index) }
    }

    override suspend fun insertItems(templateId: Long, afterItemId: Long?, texts: List<String>, type: ItemType) =
        insert(templateId, texts, type) { ids, newIds, todos ->
            ItemOrdering.insertAfter(ids, newIds, afterItemId, todos = todos)
        }

    override suspend fun insertItemsBefore(templateId: Long, beforeItemId: Long, texts: List<String>, type: ItemType) =
        insert(templateId, texts, type) { ids, newIds, todos ->
            ItemOrdering.insertBefore(ids, newIds, beforeItemId, todos = todos)
        }

    private fun insert(
        templateId: Long,
        texts: List<String>,
        type: ItemType,
        place: (List<Long>, List<Long>, Set<Long>) -> List<Long>,
    ): List<Long> {
        val newItems = texts.map { TemplateItem(nextItemId++, it.trim(), 0, type = type) }
        edit(templateId) { template ->
            val all = template.items + newItems
            val order = place(template.items.map { it.id }, newItems.map { it.id }, all.todoIds())
            template.copy(items = all.inOrder(order))
        }
        return newItems.map { it.id }
    }

    override suspend fun setItemType(itemId: Long, type: ItemType) {
        val template = templates.value.firstOrNull { t -> t.items.any { it.id == itemId } } ?: return
        edit(template.id) { t ->
            val order = ItemOrdering.changeType(t.items.map { it.id }, itemId, type == ItemType.TODO, t.items.todoIds())
            val retyped = t.items.map {
                if (it.id !=
                    itemId
                ) {
                    it
                } else {
                    it.copy(type = type, quantity = it.quantity.takeIf { type == ItemType.PACK })
                }
            }
            t.copy(items = retyped.inOrder(order))
        }
    }

    override suspend fun updateItemText(itemId: Long, text: String) {
        val template = templates.value.firstOrNull { t -> t.items.any { it.id == itemId } } ?: return
        edit(template.id) { t ->
            t.copy(items = t.items.map { if (it.id == itemId) it.copy(text = text.trim()) else it })
        }
    }

    override suspend fun setItemQuantity(itemId: Long, quantity: QuantityRule?) {
        val template = templates.value.firstOrNull { t -> t.items.any { it.id == itemId } } ?: return
        edit(template.id) { t ->
            t.copy(items = t.items.map { if (it.id == itemId) it.copy(quantity = quantity) else it })
        }
    }

    override suspend fun moveItem(templateId: Long, itemId: Long, beforeItemId: Long?) = edit(templateId) { t ->
        t.copy(
            items = t.items.inOrder(
                ItemOrdering.move(
                    t.items.map {
                        it.id
                    },
                    itemId,
                    beforeItemId,
                    todos = t.items.todoIds(),
                ),
            ),
        )
    }

    override suspend fun setOrder(templateId: Long, orderedItemIds: List<Long>) = edit(templateId) { t ->
        t.copy(items = t.items.inOrder(ItemOrdering.reorder(t.items.map { it.id }, orderedItemIds, t.items.todoIds())))
    }

    override suspend fun deleteItems(templateId: Long, itemIds: Set<Long>) = edit(templateId) { t ->
        val remaining = t.items.filter { it.id !in itemIds }
        t.copy(items = remaining.inOrder(ItemOrdering.normalize(remaining.map { it.id }, remaining.todoIds())))
    }

    override suspend fun restoreItems(templateId: Long, items: List<TemplateItem>) = edit(templateId) { t ->
        val existing = t.items.map { it.id }.toSet()
        val toRestore = items.filter { it.id !in existing }
        val all = t.items + toRestore
        val order = ItemOrdering.restore(t.items.map { it.id }, toRestore.map { it.id to it.position }, all.todoIds())
        t.copy(items = all.inOrder(order))
    }

    private fun edit(id: Long, transform: (Template) -> Template) = templates.update { all ->
        all.map { if (it.id == id) transform(it) else it }
    }
}

private fun List<TemplateItem>.todoIds() = filter { it.type == ItemType.TODO }.map { it.id }.toSet()

private fun List<TemplateItem>.inOrder(order: List<Long>): List<TemplateItem> {
    val byId = associateBy { it.id }
    return order.mapIndexed { index, id -> byId.getValue(id).copy(position = index) }
}
