package com.packinglist.core.data.repository

import com.packinglist.core.data.domain.ItemOrdering
import com.packinglist.core.database.TransactionRunner
import com.packinglist.core.database.dao.TemplateDao
import com.packinglist.core.database.model.QuantityKind
import com.packinglist.core.database.model.TemplateEntity
import com.packinglist.core.database.model.TemplateItemEntity
import com.packinglist.core.database.model.TemplateWithItems
import com.packinglist.core.model.NewTemplateItem
import com.packinglist.core.model.QuantityLimits
import com.packinglist.core.model.QuantityRule
import com.packinglist.core.model.Template
import com.packinglist.core.model.TemplateItem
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
                .mapIndexed { index, item ->
                    TemplateItemEntity(templateId = id, text = item.text, position = index).withQuantity(item.quantity)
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
            source.items.sortedBy { it.position }.map { NewTemplateItem(it.text, it.quantityRule()) },
        )
    }

    override suspend fun delete(id: Long) = transaction {
        dao.delete(id)
        dao.getAll().forEachIndexed { index, template -> dao.setTemplatePosition(template.template.id, index) }
    }

    override suspend fun insertItems(templateId: Long, afterItemId: Long?, texts: List<String>): List<Long> =
        insert(templateId, texts) { ids, newIds -> ItemOrdering.insertAfter(ids, newIds, afterItemId) }

    override suspend fun insertItemsBefore(templateId: Long, beforeItemId: Long, texts: List<String>): List<Long> =
        insert(templateId, texts) { ids, newIds -> ItemOrdering.insertBefore(ids, newIds, beforeItemId) }

    /** Adds items, then writes the order that [place] computes from (current IDs, new IDs). */
    private suspend fun insert(
        templateId: Long,
        texts: List<String>,
        place: (List<Long>, List<Long>) -> List<Long>,
    ): List<Long> = transaction {
        val items = dao.getItems(templateId)
        val newIds = dao.insertItems(
            texts.map {
                TemplateItemEntity(templateId = templateId, text = it.normalizedItem(), position = items.size)
            },
        )
        writeOrder(place(items.map { it.id }, newIds))
        dao.touch(templateId, clock.millis())
        newIds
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
        writeOrder(ItemOrdering.move(dao.getItems(templateId).map { it.id }, itemId, beforeItemId))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun setOrder(templateId: Long, orderedItemIds: List<Long>) = transaction {
        writeOrder(ItemOrdering.reorder(dao.getItems(templateId).map { it.id }, orderedItemIds))
        dao.touch(templateId, clock.millis())
    }

    override suspend fun deleteItems(templateId: Long, itemIds: Set<Long>) = transaction {
        dao.deleteItems(itemIds)
        writeOrder(dao.getItems(templateId).map { it.id })
        dao.touch(templateId, clock.millis())
    }

    override suspend fun restoreItems(templateId: Long, items: List<TemplateItem>) = transaction {
        if (dao.get(templateId) == null) return@transaction
        val existing = dao.getItems(templateId)
        val existingIds = existing.map { it.id }.toSet()
        val toRestore = items.filter { it.id !in existingIds }
        dao.insertItems(
            toRestore.map {
                TemplateItemEntity(id = it.id, templateId = templateId, text = it.text, position = it.position)
                    .withQuantity(it.quantity)
            },
        )
        writeOrder(ItemOrdering.restore(existing.map { it.id }, toRestore.map { it.id to it.position }))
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
    items = items.sortedBy { it.position }.map { TemplateItem(it.id, it.text, it.position, it.quantityRule()) },
)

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
