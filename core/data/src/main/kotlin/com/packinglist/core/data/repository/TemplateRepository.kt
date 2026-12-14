package com.packinglist.core.data.repository

import com.packinglist.core.model.Template
import com.packinglist.core.model.TemplateItem
import kotlinx.coroutines.flow.Flow

/** Templates (in template order) and their items. */
interface TemplateRepository {
    fun observeTemplates(): Flow<List<Template>>

    suspend fun getTemplates(): List<Template>

    fun observeTemplate(id: Long): Flow<Template?>

    /** Creates a template at the end of template order. */
    suspend fun create(name: String = "", itemTexts: List<String> = emptyList()): Long

    suspend fun rename(id: Long, name: String)

    /** Moves a template directly before [beforeTemplateId], or to the end when null. */
    suspend fun move(id: Long, beforeTemplateId: Long?)

    suspend fun duplicate(id: Long): Long

    suspend fun delete(id: Long)

    suspend fun insertItems(templateId: Long, afterItemId: Long?, texts: List<String>): List<Long>

    /** Inserts directly before [beforeItemId]. Returns new IDs in order. */
    suspend fun insertItemsBefore(templateId: Long, beforeItemId: Long, texts: List<String>): List<Long>

    suspend fun updateItemText(itemId: Long, text: String)

    suspend fun moveItem(templateId: Long, itemId: Long, beforeItemId: Long?)

    suspend fun setOrder(templateId: Long, orderedItemIds: List<Long>)

    suspend fun deleteItems(templateId: Long, itemIds: Set<Long>)

    suspend fun restoreItems(templateId: Long, items: List<TemplateItem>)
}
