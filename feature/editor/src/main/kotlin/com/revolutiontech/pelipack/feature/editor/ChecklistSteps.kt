package com.revolutiontech.pelipack.feature.editor

import com.revolutiontech.pelipack.core.model.ItemType
import com.revolutiontech.pelipack.core.model.QuantityRule
import com.revolutiontech.pelipack.core.model.TripDates
import com.revolutiontech.pelipack.feature.editor.undo.UndoKind
import com.revolutiontech.pelipack.feature.editor.undo.UndoStep
import com.revolutiontech.pelipack.feature.editor.undo.undoStep

// Undo steps that only need the store: each puts back the state from before the change (E-52).
/** Undo removes the added items, remembering them as they are then (typed text included) for redo. */
internal fun ChecklistStore.addItemsStep(ids: List<Long>, snapshot: (List<Long>) -> List<ChecklistItem>): UndoStep {
    var removed: List<ChecklistItem> = emptyList()
    return undoStep(
        UndoKind.ADD_ITEMS,
        undo = {
            removed = snapshot(ids)
            deleteItems(ids.toSet())
        },
        redo = { restoreItems(removed) },
    )
}

internal fun ChecklistStore.reorderStep(previousOrder: List<Long>, itemId: Long, beforeId: Long?): UndoStep = undoStep(
    UndoKind.REORDER,
    undo = { setOrder(previousOrder) },
    redo = { moveItem(itemId, beforeId) },
)

internal fun ChecklistStore.quantityStep(itemId: Long, before: QuantityRule?, after: QuantityRule?): UndoStep =
    undoStep(
        UndoKind.QUANTITY,
        undo = { setQuantity(itemId, before) },
        redo = { setQuantity(itemId, after) },
    )

internal fun ChecklistStore.tripDatesStep(before: TripDates?, after: TripDates?): UndoStep = undoStep(
    UndoKind.TRIP_DATES,
    undo = { setTripDates(before) },
    redo = { setTripDates(after) },
)

/**
 * Undo puts the type back, then the whole previous order (so the item returns exactly where it
 * was) and the quantity a to-do dropped (product spec TD-4, D-12).
 */
internal fun ChecklistStore.typeStep(previousOrder: List<Long>, item: ChecklistItem, after: ItemType): UndoStep =
    undoStep(
        UndoKind.TYPE,
        undo = {
            setItemType(item.id, item.type)
            setOrder(previousOrder)
            if (item.quantity != null) setQuantity(item.id, item.quantity)
        },
        redo = { setItemType(item.id, after) },
    )
