package com.revolutiontech.pelipack.feature.editor

import androidx.compose.runtime.Immutable
import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates

/** Every user action the editor screen can send. Built once from the ViewModel. */
@Immutable
// A holder of callbacks keeps EditorScreen's signature small and stable; one parameter per action is the point.
@Suppress("LongParameterList")
class EditorActions(
    val onBack: () -> Unit = {},
    val onTitleChange: (String) -> Unit = {},
    val onTitleImeAction: () -> Unit = {},
    val onItemTextChange: (Long, String) -> Unit = { _, _ -> },
    val onItemFocusChange: (Long, Boolean) -> Unit = { _, _ -> },
    val onBackspaceInEmptyItem: (Long) -> Unit = {},
    val onCheckedChange: (Long, Boolean) -> Unit = { _, _ -> },
    val onDeleteItem: (Long) -> Unit = {},
    val onAddItem: () -> Unit = {},
    val onAddTodo: () -> Unit = {},
    val onItemTypeChange: (Long, ItemType) -> Unit = { _, _ -> },
    val onToggleCheckedSection: () -> Unit = {},
    val onDragMove: (Any, Any) -> Unit = { _, _ -> },
    val onDragStop: () -> Unit = {},
    val onMoveItem: (Long, MoveDirection) -> Unit = { _, _ -> },
    val onConsumeFocusRequest: (Long) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onUncheckAll: () -> Unit = {},
    val onSaveAsTemplate: () -> Unit = {},
    val onDuplicate: () -> Unit = {},
    val onArchive: () -> Unit = {},
    val onUnarchive: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onQuantityChange: (Long, QuantityRule?) -> Unit = { _, _ -> },
    val onTripDatesChange: (TripDates?) -> Unit = {},
)
