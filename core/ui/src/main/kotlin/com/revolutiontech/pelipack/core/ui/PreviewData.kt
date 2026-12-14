package com.revolutiontech.pelipack.core.ui

import com.revolutiontech.pelipack.core.model.ItemPreview
import com.revolutiontech.pelipack.core.model.ListSummary
import com.revolutiontech.pelipack.core.model.TripDates
import java.time.Instant
import java.time.LocalDate

/** Sample data for previews and screenshot tests. */
object PreviewData {
    val summaries =
        listOf(
            ListSummary(
                id = 1,
                name = "Beach weekend",
                checkedCount = 3,
                totalCount = 12,
                previewItems = listOf(ItemPreview("Sunscreen"), ItemPreview("Towel", 2), ItemPreview("Swimsuit", 3)),
                updatedAt = Instant.EPOCH,
                archivedAt = null,
                tripDates = TripDates(LocalDate.of(2027, 6, 11), LocalDate.of(2027, 6, 13)),
            ),
            ListSummary(2, "Work trip — Berlin", 9, 9, emptyList(), Instant.EPOCH, null),
            ListSummary(3, "", 0, 0, emptyList(), Instant.EPOCH, null),
        )
}
