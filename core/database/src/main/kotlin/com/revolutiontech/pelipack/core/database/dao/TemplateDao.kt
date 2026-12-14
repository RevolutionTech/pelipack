package com.revolutiontech.pelipack.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.revolutiontech.pelipack.core.database.model.TemplateEntity
import com.revolutiontech.pelipack.core.database.model.TemplateItemEntity
import com.revolutiontech.pelipack.core.database.model.TemplateWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface TemplateDao {
    @Transaction
    @Query("SELECT * FROM template ORDER BY position")
    fun observeAll(): Flow<List<TemplateWithItems>>

    @Transaction
    @Query("SELECT * FROM template ORDER BY position")
    suspend fun getAll(): List<TemplateWithItems>

    @Transaction
    @Query("SELECT * FROM template WHERE id = :id")
    fun observe(id: Long): Flow<TemplateWithItems?>

    @Transaction
    @Query("SELECT * FROM template WHERE id = :id")
    suspend fun get(id: Long): TemplateWithItems?

    @Query("SELECT COALESCE(MAX(position) + 1, 0) FROM template")
    suspend fun nextPosition(): Int

    @Insert
    suspend fun insert(template: TemplateEntity): Long

    @Query("UPDATE template SET name = :name, updated_at = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("UPDATE template SET position = :position WHERE id = :id")
    suspend fun setTemplatePosition(id: Long, position: Int)

    @Query("UPDATE template SET updated_at = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("DELETE FROM template WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM template WHERE id IN (:ids)")
    suspend fun delete(ids: Set<Long>)

    /** For Replace on import (product spec S-5); items cascade. */
    @Query("DELETE FROM template")
    suspend fun deleteAll()

    @Query("SELECT * FROM template_item WHERE template_id = :templateId ORDER BY position")
    suspend fun getItems(templateId: Long): List<TemplateItemEntity>

    @Insert
    suspend fun insertItems(items: List<TemplateItemEntity>): List<Long>

    @Query("UPDATE template_item SET text = :text WHERE id = :id")
    suspend fun updateItemText(id: Long, text: String)

    /** To-dos have no quantity (product spec TD-8), so making one clears it. */
    @Query(
        "UPDATE template_item SET type = :type, " +
            "quantity_kind = CASE WHEN :type = 'TODO' THEN NULL ELSE quantity_kind END, " +
            "quantity_value = CASE WHEN :type = 'TODO' THEN NULL ELSE quantity_value END WHERE id = :id",
    )
    suspend fun setType(id: Long, type: String)

    @Query("UPDATE template_item SET quantity_kind = :kind, quantity_value = :value WHERE id = :id")
    suspend fun setQuantity(id: Long, kind: String?, value: Int?)

    @Query("UPDATE template_item SET position = :position WHERE id = :id")
    suspend fun setItemPosition(id: Long, position: Int)

    @Query("DELETE FROM template_item WHERE id IN (:ids)")
    suspend fun deleteItems(ids: Set<Long>)

    @Query("SELECT template_id FROM template_item WHERE id = :itemId")
    suspend fun templateIdOf(itemId: Long): Long?
}
