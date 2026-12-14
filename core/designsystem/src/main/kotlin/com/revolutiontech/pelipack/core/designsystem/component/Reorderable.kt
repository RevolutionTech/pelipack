package com.revolutiontech.pelipack.core.designsystem.component

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

/**
 * Drag-and-drop reordering for a LazyColumn. This wraps the third-party reorderable library so
 * feature modules don't depend on it directly and it can be swapped in one place.
 */
@Stable
class ReorderState internal constructor(internal val state: ReorderableLazyListState)

/** What a reorderable row can use to make part of itself a drag handle. */
@Stable
interface ReorderableRowScope {
    /** Drag starts immediately when this element is pressed and moved. */
    fun Modifier.dragHandle(onDragStop: () -> Unit = {}): Modifier

    /** Drag starts after a long press on this element. */
    fun Modifier.longPressDragHandle(onDragStop: () -> Unit = {}): Modifier
}

/**
 * Remembers reorder state for [lazyListState]. [onMove] is called with the keys of the dragged
 * item and the item it is moving over; update your list order in response.
 */
@Composable
fun rememberReorderState(lazyListState: LazyListState, onMove: (fromKey: Any, toKey: Any) -> Unit): ReorderState {
    val haptics = LocalHapticFeedback.current
    val state = rememberReorderableLazyListState(lazyListState) { from, to ->
        onMove(from.key, to.key)
        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }
    return ReorderState(state)
}

/** A row inside a LazyColumn that can be dragged to a new position. */
@Composable
fun LazyItemScope.ReorderableRow(
    state: ReorderState,
    key: Any,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable ReorderableRowScope.(isDragging: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    ReorderableItem(state.state, key = key, modifier = modifier, enabled = enabled) { isDragging ->
        val scope = RowScopeImpl(this, enabled) {
            haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        }
        scope.content(isDragging)
    }
}

private class RowScopeImpl(
    private val delegate: ReorderableCollectionItemScope,
    private val enabled: Boolean,
    private val onDragStarted: () -> Unit,
) : ReorderableRowScope {
    override fun Modifier.dragHandle(onDragStop: () -> Unit): Modifier = with(delegate) {
        draggableHandle(enabled = enabled, onDragStarted = { onDragStarted() }, onDragStopped = onDragStop)
    }

    override fun Modifier.longPressDragHandle(onDragStop: () -> Unit): Modifier = with(delegate) {
        longPressDraggableHandle(enabled = enabled, onDragStarted = { onDragStarted() }, onDragStopped = onDragStop)
    }
}
