package com.revolutiontech.pelipack.feature.archive

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revolutiontech.pelipack.core.data.repository.PackingListRepository
import com.revolutiontech.pelipack.core.model.ListSummary
import com.revolutiontech.pelipack.core.ui.SnackbarController
import com.revolutiontech.pelipack.core.ui.SnackbarRequest
import com.revolutiontech.pelipack.core.ui.UiText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ArchiveUiState(
    val isLoading: Boolean = true,
    val lists: List<ListSummary> = emptyList(),
    val selectedIds: Set<Long> = emptySet(),
) {
    val isSelecting: Boolean get() = selectedIds.isNotEmpty()
}

/** Archived lists, most recently archived first (product spec §4.5). */
@HiltViewModel
class ArchiveViewModel @Inject constructor(
    private val lists: PackingListRepository,
    private val snackbar: SnackbarController,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val selection = savedStateHandle.getStateFlow(SELECTION_KEY, LongArray(0))

    val uiState: StateFlow<ArchiveUiState> = combine(
        lists.observeArchivedSummaries(),
        selection,
    ) { summaries, selected ->
        val ids = summaries.map { it.id }.toSet()
        ArchiveUiState(isLoading = false, lists = summaries, selectedIds = selected.filter { it in ids }.toSet())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ArchiveUiState())

    fun onToggleSelection(id: Long) {
        val current = selection.value.toSet()
        savedStateHandle[SELECTION_KEY] = (if (id in current) current - id else current + id).toLongArray()
    }

    fun onClearSelection() {
        savedStateHandle[SELECTION_KEY] = LongArray(0)
    }

    /** A-3: unarchive with an Undo snackbar. */
    fun onUnarchiveSelection() {
        val ids = uiState.value.selectedIds
        if (ids.isEmpty()) return
        onClearSelection()
        viewModelScope.launch {
            lists.setArchived(ids, archived = false)
            snackbar.show(
                SnackbarRequest(
                    message = UiText.Plural(R.plurals.archive_unarchived, ids.size),
                    actionLabel = UiText.Res(R.string.archive_undo),
                    onAction = { lists.setArchived(ids, archived = true) },
                ),
            )
        }
    }

    /** A-4: delete permanently, after the screen has asked for confirmation. */
    fun onDeleteSelection() {
        val ids = uiState.value.selectedIds
        if (ids.isEmpty()) return
        onClearSelection()
        viewModelScope.launch { lists.delete(ids) }
    }

    private companion object {
        const val SELECTION_KEY = "selection"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
