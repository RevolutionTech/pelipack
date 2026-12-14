package com.packinglist.feature.lists

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.packinglist.core.data.domain.CreateListFromTemplatesUseCase
import com.packinglist.core.data.domain.mergedItemTexts
import com.packinglist.core.data.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class TemplateOption(val id: Long, val name: String, val itemCount: Int, val isSelected: Boolean)

@Immutable
data class NewListUiState(
    val isLoading: Boolean = true,
    /** Every template, in template order (N-1). */
    val templates: List<TemplateOption> = emptyList(),
    /** Items the new list will have, after merging duplicates (N-4). */
    val itemCount: Int = 0,
    val selectedCount: Int = 0,
    /** The name used when the name field is left blank (N-3). */
    val defaultName: String = "",
)

sealed interface NewListEvent {
    /** The list was created. [focusTitle] is true for an untitled, empty list (E-14). */
    data class Created(val listId: Long, val focusTitle: Boolean) : NewListEvent
}

/** The New list sheet: pick zero or more templates and create a list (product spec §4.4). */
@HiltViewModel
class NewListViewModel @Inject constructor(
    templates: TemplateRepository,
    private val createListFromTemplates: CreateListFromTemplatesUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val selection = savedStateHandle.getStateFlow(SELECTION_KEY, LongArray(0))
    private val events = Channel<NewListEvent>(Channel.BUFFERED)
    val eventFlow: Flow<NewListEvent> = events.receiveAsFlow()
    private var isCreating = false

    val uiState: StateFlow<NewListUiState> =
        combine(templates.observeTemplates(), selection) { all, selectedArray ->
            val selectedIds = selectedArray.toSet()
            val selected = all.filter { it.id in selectedIds }
            NewListUiState(
                isLoading = false,
                templates = all.map { TemplateOption(it.id, it.name, it.items.size, it.id in selectedIds) },
                itemCount = mergedItemTexts(selected).size,
                selectedCount = selected.size,
                defaultName = selected.map { it.name.trim() }.filter { it.isNotEmpty() }.joinToString(" + "),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NewListUiState())

    fun onToggleTemplate(id: Long) {
        val current = selection.value.toSet()
        savedStateHandle[SELECTION_KEY] = (if (id in current) current - id else current + id).toLongArray()
    }

    fun onCreate(name: String) {
        if (isCreating) return
        isCreating = true
        val selectedIds =
            uiState.value.templates
                .filter { it.isSelected }
                .map { it.id }
                .toSet()
        viewModelScope.launch {
            val listId = createListFromTemplates(selectedIds, name)
            reset()
            isCreating = false
            events.send(NewListEvent.Created(listId, focusTitle = selectedIds.isEmpty() && name.isBlank()))
        }
    }

    /** Clears the selection, e.g. when the sheet is dismissed. */
    fun reset() {
        savedStateHandle[SELECTION_KEY] = LongArray(0)
    }

    private companion object {
        const val SELECTION_KEY = "new_list_selection"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
