package com.revolutiontech.pelipack.core.model

import java.time.Instant

/** A packing list for one trip. [items] are in their global order (see technical spec §6.1). */
data class PackingList(
    val id: Long,
    val name: String,
    val items: List<ListItem>,
    val checkedSectionExpanded: Boolean,
    val createdAt: Instant,
    val updatedAt: Instant,
    val archivedAt: Instant?,
    /** Set when the list was created, editable later; never changes items (product spec QD-5). */
    val tripDates: TripDates? = null,
) {
    val isArchived: Boolean get() = archivedAt != null
}

/**
 * One line of a packing list. [position] is the item's index in the list's single global order,
 * which covers checked and unchecked items alike. Checking an item never changes its position.
 */
data class ListItem(
    val id: Long,
    val text: String,
    val isChecked: Boolean,
    val position: Int,
    /** Null when the item has no quantity (product spec Q-1, QD-4). Always null for to-dos (TD-8). */
    val quantity: Int? = null,
    val type: ItemType = ItemType.PACK,
)

/** An item to add to a new list. */
data class NewListItem(val text: String, val quantity: Int? = null, val type: ItemType = ItemType.PACK)

/** An unchecked item shown on a list card. */
data class ItemPreview(val text: String, val quantity: Int? = null)

/**
 * What the Lists and Archive screens need to show a list card. [checkedCount], [totalCount] and
 * [previewItems] cover to-dos and packing items alike; the preview keeps list order, so to-dos come
 * first (product spec TD-11).
 */
data class ListSummary(
    val id: Long,
    val name: String,
    val checkedCount: Int,
    val totalCount: Int,
    val previewItems: List<ItemPreview>,
    val updatedAt: Instant,
    val archivedAt: Instant?,
    val tripDates: TripDates? = null,
) {
    val isPacked: Boolean get() = totalCount > 0 && checkedCount == totalCount
}
