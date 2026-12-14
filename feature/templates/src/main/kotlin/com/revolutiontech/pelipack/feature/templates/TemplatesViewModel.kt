package com.revolutiontech.pelipack.feature.templates

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Immutable
data class TemplateRowUi(val id: Long, val name: String, val itemCount: Int)

@Immutable
data class TemplatesUiState(val isLoading: Boolean = true, val templates: List<TemplateRowUi> = emptyList())

enum class TemplateMove { UP, DOWN, TOP, BOTTOM }

sealed interface TemplatesEvent {
    data class OpenTemplate(val id: Long, val isNew: Boolean) : TemplatesEvent
}

/** Templates in template order, reorderable (product spec §4.3). */
@HiltViewModel
class TemplatesViewModel @Inject constructor(private val templates: TemplateRepository) : ViewModel() {
    private val dragOrder = MutableStateFlow<List<Long>?>(null)
    private var draggingId: Long? = null
    private val writeMutex = Mutex()
    private val events = Channel<TemplatesEvent>(Channel.BUFFERED)
    val eventFlow: Flow<TemplatesEvent> = events.receiveAsFlow()

    val uiState: StateFlow<TemplatesUiState> =
        combine(templates.observeTemplates(), dragOrder) { all, drag ->
            val rows = all.map { TemplateRowUi(it.id, it.name, it.items.size) }
            // Keep the optimistic order while dragging, and until the database has caught up.
            val ordered =
                if (drag != null && drag.toSet() == rows.map { it.id }.toSet()) {
                    val byId = rows.associateBy { it.id }
                    drag.map(byId::getValue)
                } else {
                    rows
                }
            if (draggingId == null && drag != null && drag == rows.map { it.id }) dragOrder.value = null
            TemplatesUiState(isLoading = false, templates = ordered)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TemplatesUiState())

    fun onCreateTemplate() {
        viewModelScope.launch {
            val id = templates.create()
            events.send(TemplatesEvent.OpenTemplate(id, isNew = true))
        }
    }

    fun onDragMove(fromKey: Any, toKey: Any) {
        val from = fromKey as? Long ?: return
        val to = toKey as? Long ?: return
        val order = (dragOrder.value ?: uiState.value.templates.map { it.id }).toMutableList()
        val fromIndex = order.indexOf(from)
        val toIndex = order.indexOf(to)
        if (fromIndex < 0 || toIndex < 0) return
        draggingId = from
        order.add(toIndex, order.removeAt(fromIndex))
        dragOrder.value = order
    }

    /** T-2: the new order is saved when the drag ends. */
    fun onDragStop() {
        val moved = draggingId ?: return
        draggingId = null
        val order = dragOrder.value ?: return
        val beforeId = order.getOrNull(order.indexOf(moved) + 1)
        viewModelScope.launch { writeMutex.withLock { templates.move(moved, beforeId) } }
    }

    /** Reorder without dragging, for accessibility services (E-33, T-2). */
    fun onMove(id: Long, move: TemplateMove) {
        val order = uiState.value.templates.map { it.id }
        val index = order.indexOf(id)
        val target =
            when (move) {
                TemplateMove.UP -> index - 1
                TemplateMove.DOWN -> index + 1
                TemplateMove.TOP -> 0
                TemplateMove.BOTTOM -> order.lastIndex
            }
        if (index < 0 || target !in order.indices || target == index) return
        // Insert before whatever sits at the target index once the moved template is taken out; null means last.
        val beforeId = (order - id).getOrNull(target)
        viewModelScope.launch { writeMutex.withLock { templates.move(id, beforeId) } }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
