package com.revolutiontech.pelipack.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.revolutiontech.pelipack.core.database.model.ListItemEntity
import com.revolutiontech.pelipack.core.database.model.ListWithItems
import com.revolutiontech.pelipack.core.database.model.PackingListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PackingListDao {
    @Transaction
    @Query("SELECT * FROM packing_list WHERE archived_at IS NULL ORDER BY updated_at DESC")
    fun observeActive(): Flow<List<ListWithItems>>

    @Transaction
    @Query("SELECT * FROM packing_list WHERE archived_at IS NOT NULL ORDER BY archived_at DESC")
    fun observeArchived(): Flow<List<ListWithItems>>

    @Transaction
    @Query("SELECT * FROM packing_list WHERE id = :id")
    fun observeList(id: Long): Flow<ListWithItems?>

    @Transaction
    @Query("SELECT * FROM packing_list WHERE id = :id")
    suspend fun getList(id: Long): ListWithItems?

    /** Every list, active and archived, for export (product spec S-2). */
    @Transaction
    @Query("SELECT * FROM packing_list ORDER BY id")
    suspend fun getAll(): List<ListWithItems>

    /** For Replace on import (S-5); items cascade. */
    @Query("DELETE FROM packing_list")
    suspend fun deleteAll()

    @Insert
    suspend fun insertList(list: PackingListEntity): Long

    @Query("UPDATE packing_list SET name = :name, updated_at = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("UPDATE packing_list SET archived_at = :archivedAt, updated_at = :now WHERE id IN (:ids)")
    suspend fun setArchivedAt(ids: Set<Long>, archivedAt: Long?, now: Long)

    @Query("UPDATE packing_list SET trip_start = :start, trip_end = :end, updated_at = :now WHERE id = :id")
    suspend fun setTripDates(id: Long, start: Long?, end: Long?, now: Long)

    @Query("UPDATE packing_list SET checked_expanded = :expanded WHERE id = :id")
    suspend fun setCheckedExpanded(id: Long, expanded: Boolean)

    @Query("UPDATE packing_list SET updated_at = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long)

    @Query("DELETE FROM packing_list WHERE id IN (:ids)")
    suspend fun delete(ids: Set<Long>)

    @Query("SELECT * FROM list_item WHERE list_id = :listId ORDER BY position")
    suspend fun getItems(listId: Long): List<ListItemEntity>

    @Insert
    suspend fun insertItems(items: List<ListItemEntity>): List<Long>

    @Query("UPDATE list_item SET text = :text WHERE id = :id")
    suspend fun updateItemText(id: Long, text: String)

    /** To-dos have no quantity (product spec TD-8), so making one clears it. */
    @Query(
        "UPDATE list_item SET type = :type, " +
            "quantity = CASE WHEN :type = 'TODO' THEN NULL ELSE quantity END WHERE id = :id",
    )
    suspend fun setType(id: Long, type: String)

    @Query("UPDATE list_item SET quantity = :quantity WHERE id = :id")
    suspend fun setQuantity(id: Long, quantity: Int?)

    @Query("UPDATE list_item SET is_checked = :checked WHERE id = :id")
    suspend fun setChecked(id: Long, checked: Boolean)

    @Query("UPDATE list_item SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Query("DELETE FROM list_item WHERE id IN (:ids)")
    suspend fun deleteItems(ids: Set<Long>)

    @Query("SELECT list_id FROM list_item WHERE id = :itemId")
    suspend fun listIdOf(itemId: Long): Long?
}
