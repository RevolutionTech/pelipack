package com.revolutiontech.pelipack.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "packing_list",
    indices = [Index("archived_at", "updated_at")],
)
data class PackingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "archived_at") val archivedAt: Long? = null,
    @ColumnInfo(name = "checked_expanded", defaultValue = "1") val checkedExpanded: Boolean = true,
    /** Trip dates as epoch days; both null when the list has no dates. Added in version 2. */
    @ColumnInfo(name = "trip_start") val tripStart: Long? = null,
    @ColumnInfo(name = "trip_end") val tripEnd: Long? = null,
)

@Entity(
    tableName = "list_item",
    foreignKeys = [
        ForeignKey(
            entity = PackingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["list_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("list_id", "position")],
)
data class ListItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "list_id") val listId: Long,
    val text: String,
    @ColumnInfo(name = "is_checked", defaultValue = "0") val isChecked: Boolean = false,
    val position: Int,
    /** Null = no quantity. Added in version 2. */
    val quantity: Int? = null,
    /** [ItemTypeCode]. Added in version 3; existing items became packing items. */
    @ColumnInfo(defaultValue = ItemTypeCode.PACK) val type: String = ItemTypeCode.PACK,
)

@Entity(
    tableName = "template",
    indices = [Index("position")],
)
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "template_item",
    foreignKeys = [
        ForeignKey(
            entity = TemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["template_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("template_id", "position")],
)
data class TemplateItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "template_id") val templateId: Long,
    val text: String,
    val position: Int,
    /** [QuantityKind] code, or null = no quantity. Added in version 2. */
    @ColumnInfo(name = "quantity_kind") val quantityKind: String? = null,
    /** The fixed count, or the per-day maximum. Added in version 2. */
    @ColumnInfo(name = "quantity_value") val quantityValue: Int? = null,
    /** [ItemTypeCode]. Added in version 3; existing items became packing items. */
    @ColumnInfo(defaultValue = ItemTypeCode.PACK) val type: String = ItemTypeCode.PACK,
)

/** Stable codes stored in `list_item.type` and `template_item.type`. Never store enum ordinals. */
object ItemTypeCode {
    const val PACK = "PACK"
    const val TODO = "TODO"
}

/** Stable codes stored in `template_item.quantity_kind`. Never store enum ordinals. */
object QuantityKind {
    const val FIXED = "FIXED"
    const val PER_DAY = "PER_DAY"
}

data class ListWithItems(
    @Embedded val list: PackingListEntity,
    @Relation(parentColumn = "id", entityColumn = "list_id")
    val items: List<ListItemEntity>,
)

data class TemplateWithItems(
    @Embedded val template: TemplateEntity,
    @Relation(parentColumn = "id", entityColumn = "template_id")
    val items: List<TemplateItemEntity>,
)
