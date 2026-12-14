package com.revolutiontech.pelipack.core.data.repository

import com.revolutiontech.pelipack.core.data.domain.ItemOrdering
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.database.dao.TemplateDao
import com.revolutiontech.pelipack.core.database.model.ItemTypeCode
import com.revolutiontech.pelipack.core.database.model.QuantityKind
import com.revolutiontech.pelipack.core.database.model.TemplateEntity
import com.revolutiontech.pelipack.core.database.model.TemplateItemEntity
import com.revolutiontech.pelipack.core.database.model.TemplateWithItems
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityLimits
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.Template
import com.revolutiontech.pelipack.core.model.TemplateItem
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineTemplateRepository @Inject constructor(
    private val dao: TemplateDao,
    private val transaction: TransactionRunner,
    private val clock: Clock,
) : TemplateRepository {
    override fun observeTemplates(): Flow<List<Template>> = dao.observeAll().map { all -> all.map { it.toModel() } }

    override suspend fun getTemplates(): List<Template> = dao.getAll().map { it.toModel() }

    override fun observeTemplate(id: Long): Flow<Template?> = dao.observe(id).map { it?.toModel() }

    override suspend fun createWithItems(name: String, items: List<NewTemplateItem>): Long = transaction {
        val now = clock.millis()
        val id = dao.insert(
            TemplateEntity(
                name = name.normalizedName(),
                position = dao.nextPosition(),
                createdAt = now,
                updatedAt = now,
            ),
        )
        dao.insertItems(
            items.map { it.copy(text = it.text.normalizedItem()) }
                .filter { it.text.isNotEmpty() }
                .sortedBy { it.type != ItemType.TODO }
                .mapIndexed { index, item ->
                    TemplateItemEntity(templateId = id, text = item.text, position = index, type = item.type.code)
                        .withQuantity(item.quantity.takeIf { item.type == ItemType.PACK })
                },
        )
        id
    }

    override suspend fun rename(id: Long, name: String) = dao.rename(id, name.normalizedName(), clock.millis())

    override suspend fun move(id: Long, beforeTemplateId: Long?) = transaction {
        val order = ItemOrdering.move(dao.getAll().map { it.template.id }, id, beforeTemplateId)
        order.forEachIndexed { index, templateId -> dao.setTemplatePosition(templateId, index) }
    }

    override suspend fun duplicate(id: Long): Long = transaction {
        val source = checkNotNull(dao.get(id)) { "Template $id does not exist" }
        createWithItems(
            source.template.name,
            source.items.sortedBy {
                it.position
            }.map { NewTemplateItem(it.text, it.quantityRule(), itemTypeOf(it.type)) },
        )
    }

    override suspend fun delete(id: Long) = transaction {
        dao.delete(id)
        dao.getAll().forEachIndexed { index, template -> dao.setTemplatePosition(template.template.id, index) }
    }

    override suspend fun insertItems(templateId: Long, afterItemId: Long?, texts: List<String>, type: ItemType) =
        insert(templateId, texts, type) { ids, newIds, todos ->
            ItemOrdering.insertAfter(ids, newIds, afterItemId, todos = todos)
        }

    override suspend fun insertItemsBefore(templateId: Long, beforeItemId: Long, texts: List<String>, type: ItemType) =
        insert(templateId, texts, type) { ids, newIds, todos ->
            ItemOrdering.insertBefore(ids, newIds, beforeItemId, todos = todos)
        }

    /** Adds items, then writes the order that [place] computes from (current IDs, new IDs, to-do IDs). */
    private suspend fun insert(
        templateId: Long,
        texts: List<String>,
        type: ItemType,
        place: (List<Long>, List<Long>, Set<Long>) -> List<Long>,
    ): List<Long> = transaction {
        val items = dao.getItems(templateId)
        val newIds = dao.insertItems(
            texts.map {
                TemplateItemEntity(
                    templateId = templateId,
                    text = it.normalizedItem(),
                    position = items.size,
                    type = type.code,
                )
            },
        )
        val todos = items.todoIds() + if (type == ItemType.TODO) newIds else emptyList()
        writeOrder(place(items.map { it.id }, newIds, todos))
        dao.touch(templateId, clock.millis())
        newIds
    }

    override suspend fun setItemType(itemId: Long, type: ItemType) = transaction {
        val templateId = dao.templateIdOf(itemId) ?: return@transaction
        val items = dao.getItems(templateId)
        dao.setType(itemId, type.code)
        writeOrder(ItemOrdering.changeType(items.map { it.id }, itemId, type == ItemType.TODO, items.todoIds()))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun updateItemText(itemId: Long, text: String) = transaction {
        val templateId = dao.templateIdOf(itemId) ?: return@transaction
        dao.updateItemText(itemId, text.normalizedItem())
        dao.touch(templateId, clock.millis())
    }

    override suspend fun setItemQuantity(itemId: Long, quantity: QuantityRule?) = transaction {
        val templateId = dao.templateIdOf(itemId) ?: return@transaction
        val stored = TemplateItemEntity(templateId = templateId, text = "", position = 0).withQuantity(quantity)
        dao.setQuantity(itemId, stored.quantityKind, stored.quantityValue)
        dao.touch(templateId, clock.millis())
    }

    override suspend fun moveItem(templateId: Long, itemId: Long, beforeItemId: Long?) = transaction {
        val items = dao.getItems(templateId)
        writeOrder(ItemOrdering.move(items.map { it.id }, itemId, beforeItemId, todos = items.todoIds()))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun setOrder(templateId: Long, orderedItemIds: List<Long>) = transaction {
        val items = dao.getItems(templateId)
        writeOrder(ItemOrdering.reorder(items.map { it.id }, orderedItemIds, items.todoIds()))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun deleteItems(templateId: Long, itemIds: Set<Long>) = transaction {
        dao.deleteItems(itemIds)
        val remaining = dao.getItems(templateId)
        writeOrder(ItemOrdering.normalize(remaining.map { it.id }, remaining.todoIds()))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun restoreItems(templateId: Long, items: List<TemplateItem>) = transaction {
        if (dao.get(templateId) == null) return@transaction
        val existing = dao.getItems(templateId)
        val existingIds = existing.map { it.id }.toSet()
        val toRestore = items.filter { it.id !in existingIds }
        dao.insertItems(
            toRestore.map {
                TemplateItemEntity(
                    id = it.id,
                    templateId = templateId,
                    text = it.text,
                    position = it.position,
                    type = it.type.code,
                ).withQuantity(it.quantity)
            },
        )
        val todos = existing.todoIds() + toRestore.filter { it.type == ItemType.TODO }.map { it.id }
        writeOrder(ItemOrdering.restore(existing.map { it.id }, toRestore.map { it.id to it.position }, todos))
        dao.touch(templateId, clock.millis())
    }

    private suspend fun writeOrder(order: List<Long>) {
        order.forEachIndexed { index, id -> dao.setItemPosition(id, index) }
    }
}

private fun TemplateWithItems.toModel() = Template(
    id = template.id,
    name = template.name,
    position = template.position,
    items = items.sortedBy { it.position }.map {
        val type = itemTypeOf(it.type)
        TemplateItem(it.id, it.text, it.position, it.quantityRule().takeIf { type == ItemType.PACK }, type)
    },
)

private fun List<TemplateItemEntity>.todoIds(): Set<Long> =
    filter { it.type == ItemTypeCode.TODO }.map { it.id }.toSet()

/** Reads the stored rule. Unknown kinds or out-of-range values read as no quantity, never a crash. */
private fun TemplateItemEntity.quantityRule(): QuantityRule? {
    val value = quantityValue?.takeIf { it in QuantityLimits.range } ?: return null
    return when (quantityKind) {
        QuantityKind.FIXED -> QuantityRule.Fixed(value)
        QuantityKind.PER_DAY -> QuantityRule.PerDay(value)
        else -> null
    }
}

private fun TemplateItemEntity.withQuantity(rule: QuantityRule?): TemplateItemEntity = when (rule) {
    null -> copy(quantityKind = null, quantityValue = null)
    is QuantityRule.Fixed -> copy(quantityKind = QuantityKind.FIXED, quantityValue = QuantityLimits.clamp(rule.count))
    is QuantityRule.PerDay -> copy(quantityKind = QuantityKind.PER_DAY, quantityValue = QuantityLimits.clamp(rule.max))
}
