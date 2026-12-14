package com.revolutiontech.pelipack.feature.lists

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revolutiontech.pelipack.core.data.domain.CreateListFromTemplatesUseCase
import com.revolutiontech.pelipack.core.data.domain.mergedItems
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.core.model.dayCount
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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
    /** Packing items the new list will have, after merging duplicates (N-4); to-dos are in [todoCount]. */
    val itemCount: Int = 0,
    val todoCount: Int = 0,
    val selectedCount: Int = 0,
    /** The name used when the name field is left blank (N-3). */
    val defaultName: String = "",
    /** Optional trip dates; quantities are worked out for them (Q-6, Q-7). */
    val tripDates: TripDates? = null,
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

    /** Start and end as epoch days, or empty for no dates. Kept across process death. */
    private val tripDays = savedStateHandle.getStateFlow(TRIP_DATES_KEY, LongArray(0))
    private val events = Channel<NewListEvent>(Channel.BUFFERED)
    val eventFlow: Flow<NewListEvent> = events.receiveAsFlow()
    private var isCreating = false

    val uiState: StateFlow<NewListUiState> =
        combine(templates.observeTemplates(), selection, tripDays) { all, selectedArray, days ->
            val selectedIds = selectedArray.toSet()
            val selected = all.filter { it.id in selectedIds }
            val tripDates = days.toTripDates()
            val merged = mergedItems(selected, tripDates.dayCount)
            NewListUiState(
                isLoading = false,
                templates = all.map { TemplateOption(it.id, it.name, it.items.size, it.id in selectedIds) },
                itemCount = merged.count { it.type == ItemType.PACK },
                todoCount = merged.count { it.type == ItemType.TODO },
                selectedCount = selected.size,
                defaultName = selected.map { it.name.trim() }.filter { it.isNotEmpty() }.joinToString(" + "),
                tripDates = tripDates,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NewListUiState())

    fun onToggleTemplate(id: Long) {
        val current = selection.value.toSet()
        savedStateHandle[SELECTION_KEY] = (if (id in current) current - id else current + id).toLongArray()
    }

    fun onTripDatesChange(dates: TripDates?) {
        savedStateHandle[TRIP_DATES_KEY] =
            dates?.let { longArrayOf(it.start.toEpochDay(), it.end.toEpochDay()) } ?: LongArray(0)
    }

    fun onCreate(name: String) {
        if (isCreating) return
        isCreating = true
        val selectedIds =
            uiState.value.templates
                .filter { it.isSelected }
                .map { it.id }
                .toSet()
        val tripDates = tripDays.value.toTripDates()
        viewModelScope.launch {
            val listId = createListFromTemplates(selectedIds, name, tripDates)
            reset()
            isCreating = false
            events.send(NewListEvent.Created(listId, focusTitle = selectedIds.isEmpty() && name.isBlank()))
        }
    }

    /** Clears the selection, e.g. when the sheet is dismissed. */
    fun reset() {
        savedStateHandle[SELECTION_KEY] = LongArray(0)
        savedStateHandle[TRIP_DATES_KEY] = LongArray(0)
    }

    private companion object {
        const val SELECTION_KEY = "new_list_selection"
        const val TRIP_DATES_KEY = "new_list_trip_dates"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

private fun LongArray.toTripDates(): TripDates? = if (size == 2 &&
    this[1] >= this[0]
) {
    TripDates(LocalDate.ofEpochDay(this[0]), LocalDate.ofEpochDay(this[1]))
} else {
    null
}
