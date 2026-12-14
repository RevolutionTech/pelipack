package com.packinglist.core.model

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
) {
    val isArchived: Boolean get() = archivedAt != null
}

/**
 * One line of a packing list. [position] is the item's index in the list's single global order,
 * which covers checked and unchecked items alike. Checking an item never changes its position.
 */
data class ListItem(val id: Long, val text: String, val isChecked: Boolean, val position: Int)

/** What the Lists and Archive screens need to show a list card. */
data class ListSummary(
    val id: Long,
    val name: String,
    val checkedCount: Int,
    val totalCount: Int,
    val previewItems: List<String>,
    val updatedAt: Instant,
    val archivedAt: Instant?,
) {
    val isPacked: Boolean get() = totalCount > 0 && checkedCount == totalCount
}
