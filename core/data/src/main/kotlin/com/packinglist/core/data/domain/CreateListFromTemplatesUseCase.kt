package com.packinglist.core.data.domain

import com.packinglist.core.data.repository.PackingListRepository
import com.packinglist.core.data.repository.TemplateRepository
import com.packinglist.core.model.TripDates
import com.packinglist.core.model.dayCount
import javax.inject.Inject

/**
 * Creates a list from the selected templates (product spec N-6 – N-10, Q-7, Q-8).
 *
 * Items come in template order (never selection order), then in each template's own order, with
 * duplicates merged. Quantity rules are worked out for [TripDates] (one day without dates). Text
 * and quantities are copied, so later template edits don't affect the list (T-6).
 */
class CreateListFromTemplatesUseCase @Inject constructor(
    private val templates: TemplateRepository,
    private val lists: PackingListRepository,
) {
    suspend operator fun invoke(selectedTemplateIds: Set<Long>, name: String, tripDates: TripDates? = null): Long {
        val selected = templates.getTemplates().filter { it.id in selectedTemplateIds }
        val finalName =
            name.trim().ifEmpty {
                selected.map { it.name.trim() }.filter { it.isNotEmpty() }.joinToString(" + ")
            }
        return lists.createList(finalName, mergedItems(selected, tripDates.dayCount), tripDates)
    }
}
