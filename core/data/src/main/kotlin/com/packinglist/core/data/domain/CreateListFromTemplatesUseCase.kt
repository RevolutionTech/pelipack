package com.packinglist.core.data.domain

import com.packinglist.core.data.repository.PackingListRepository
import com.packinglist.core.data.repository.TemplateRepository
import javax.inject.Inject

/**
 * Creates a list from the selected templates (product spec N-6 – N-10).
 *
 * Items come in template order (never selection order), then in each template's own order, with
 * duplicates merged. Text is copied, so later template edits don't affect the list (T-6).
 */
class CreateListFromTemplatesUseCase @Inject constructor(
    private val templates: TemplateRepository,
    private val lists: PackingListRepository,
) {
    suspend operator fun invoke(selectedTemplateIds: Set<Long>, name: String): Long {
        val selected = templates.getTemplates().filter { it.id in selectedTemplateIds }
        val finalName =
            name.trim().ifEmpty {
                selected.map { it.name.trim() }.filter { it.isNotEmpty() }.joinToString(" + ")
            }
        return lists.createList(finalName, mergedItemTexts(selected))
    }
}
