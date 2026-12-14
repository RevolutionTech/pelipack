package com.packinglist.feature.editor

import androidx.compose.runtime.Immutable
import com.packinglist.core.model.QuantityRule
import com.packinglist.core.model.TripDates

@Immutable
data class EditorUiState(
    val isLoading: Boolean = true,
    /** The checklist no longer exists (for example, it was just deleted). The screen closes. */
    val isMissing: Boolean = false,
    val isTemplate: Boolean = false,
    val title: String = "",
    val isArchived: Boolean = false,
    val uncheckedItems: List<EditorItem> = emptyList(),
    val checkedItems: List<EditorItem> = emptyList(),
    val checkedSectionExpanded: Boolean = true,
    val focusedItemId: Long? = null,
    val focusRequest: FocusRequest? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    /** Lists only (product spec Q-9, Q-9a). */
    val tripDates: TripDates? = null,
) {
    /** Archived lists are read-only until unarchived (product spec A-2). */
    val isReadOnly: Boolean get() = isArchived
}

/** [quantity] is always [QuantityRule.Fixed] in a list; a template may also use per-day rules. */
@Immutable
data class EditorItem(val id: Long, val text: String, val isChecked: Boolean, val quantity: QuantityRule? = null)

/** A text field in the editor. */
sealed interface FieldTarget {
    data object Title : FieldTarget

    data class Item(val id: Long) : FieldTarget
}

/**
 * Asks the UI to focus [target] and put the cursor at [cursor] (null = end of text). [token]
 * makes each request distinct, so the same field can be asked twice.
 */
@Immutable
data class FocusRequest(val target: FieldTarget, val cursor: Int?, val token: Long)

/** Reorder without dragging, for accessibility services (product spec E-33). */
enum class MoveDirection { UP, DOWN, TOP, BOTTOM }

sealed interface EditorEvent {
    data object NavigateBack : EditorEvent

    data class OpenList(val id: Long) : EditorEvent

    data class OpenTemplate(val id: Long) : EditorEvent
}
