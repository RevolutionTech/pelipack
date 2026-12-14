package com.revolutiontech.pelipack.feature.editor

import androidx.compose.runtime.Immutable
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates

@Immutable
data class EditorUiState(
    val isLoading: Boolean = true,
    /** The checklist no longer exists (for example, it was just deleted). The screen closes. */
    val isMissing: Boolean = false,
    val isTemplate: Boolean = false,
    val title: String = "",
    val isArchived: Boolean = false,
    /** Unchecked to-dos, shown first in the To do section (product spec TD-2). */
    val todoItems: List<EditorItem> = emptyList(),
    /** Unchecked packing items. */
    val uncheckedItems: List<EditorItem> = emptyList(),
    /** Checked items of both types, to-dos first (TD-7). */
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

    /** The To do section and the Pack heading show only when there are to-dos (D-9). */
    val hasTodos: Boolean get() = todoItems.isNotEmpty() || checkedItems.any { it.type == ItemType.TODO }

    val allItems: List<EditorItem> get() = todoItems + uncheckedItems + checkedItems
}

/**
 * [quantity] is always [QuantityRule.Fixed] in a list; a template may also use per-day rules. To-dos
 * have no quantity (TD-8).
 */
@Immutable
data class EditorItem(
    val id: Long,
    val text: String,
    val isChecked: Boolean,
    val quantity: QuantityRule? = null,
    val type: ItemType = ItemType.PACK,
)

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
