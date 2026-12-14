package com.packinglist.core.ui

import com.packinglist.core.model.ListSummary
import java.time.Instant

/** Sample data for previews and screenshot tests. */
object PreviewData {
    val summaries =
        listOf(
            ListSummary(1, "Beach weekend", 3, 12, listOf("Sunscreen", "Towel", "Swimsuit"), Instant.EPOCH, null),
            ListSummary(2, "Work trip — Berlin", 9, 9, emptyList(), Instant.EPOCH, null),
            ListSummary(3, "", 0, 0, emptyList(), Instant.EPOCH, null),
        )
}
