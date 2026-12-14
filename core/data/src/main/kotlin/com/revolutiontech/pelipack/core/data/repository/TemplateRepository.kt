package com.revolutiontech.pelipack.core.data.repository

import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.NewTemplateItem
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.Template
import com.revolutiontech.pelipack.core.model.TemplateItem
import kotlinx.coroutines.flow.Flow

/** Templates (in template order) and their items. */
interface TemplateRepository {
    fun observeTemplates(): Flow<List<Template>>

    suspend fun getTemplates(): List<Template>

    fun observeTemplate(id: Long): Flow<Template?>

    /** Creates a template at the end of template order. */
    suspend fun create(name: String = "", itemTexts: List<String> = emptyList()): Long =
        createWithItems(name, itemTexts.map { NewTemplateItem(it) })

    /** Creates a template at the end of template order, with item quantities. Blank items are skipped. */
    suspend fun createWithItems(name: String, items: List<NewTemplateItem>): Long

    suspend fun rename(id: Long, name: String)

    /** Moves a template directly before [beforeTemplateId], or to the end when null. */
    suspend fun move(id: Long, beforeTemplateId: Long?)

    suspend fun duplicate(id: Long): Long

    suspend fun delete(id: Long)

    /** Inserts items of [type] after [afterItemId], or at the end of that type's items when null. */
    suspend fun insertItems(
        templateId: Long,
        afterItemId: Long?,
        texts: List<String>,
        type: ItemType = ItemType.PACK,
    ): List<Long>

    /** Inserts items of [type] directly before [beforeItemId]. Returns new IDs in order. */
    suspend fun insertItemsBefore(
        templateId: Long,
        beforeItemId: Long,
        texts: List<String>,
        type: ItemType = ItemType.PACK,
    ): List<Long>

    /** Makes an item a to-do (dropping its quantity) or a packing item (product spec TD-4). */
    suspend fun setItemType(itemId: Long, type: ItemType)

    suspend fun updateItemText(itemId: Long, text: String)

    /** Sets an item's quantity rule, or removes it with null (product spec Q-3). */
    suspend fun setItemQuantity(itemId: Long, quantity: QuantityRule?)

    suspend fun moveItem(templateId: Long, itemId: Long, beforeItemId: Long?)

    suspend fun setOrder(templateId: Long, orderedItemIds: List<Long>)

    suspend fun deleteItems(templateId: Long, itemIds: Set<Long>)

    suspend fun restoreItems(templateId: Long, items: List<TemplateItem>)
}
