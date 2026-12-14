package com.revolutiontech.pelipack.feature.editor.undo

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What kind of change an [UndoStep] reverses. The UI can map it to a label. */
enum class UndoKind {
    CHECK,
    UNCHECK_ALL,
    ADD_ITEMS,
    DELETE_ITEMS,
    EDIT_TEXT,
    RENAME,
    REORDER,
    QUANTITY,
    TRIP_DATES,
    TYPE,
}

/** One reversible change (technical spec §6.5). */
interface UndoStep {
    val kind: UndoKind

    suspend fun undo()

    suspend fun redo()
}

fun undoStep(kind: UndoKind, undo: suspend () -> Unit, redo: suspend () -> Unit): UndoStep = object : UndoStep {
    override val kind = kind

    override suspend fun undo() = undo()

    override suspend fun redo() = redo()
}

/**
 * The editor's undo/redo history (product spec E-51 – E-55). Not thread-safe: callers serialize
 * access (the editor runs every write under one mutex).
 */
class UndoHistory(private val capacity: Int = DEFAULT_CAPACITY) {
    private val undoSteps = ArrayDeque<UndoStep>()
    private val redoSteps = ArrayDeque<UndoStep>()
    private val _canUndo = MutableStateFlow(false)
    private val _canRedo = MutableStateFlow(false)

    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    /** The step [undo] would reverse next. */
    val latest: UndoStep? get() = undoSteps.lastOrNull()

    /** Records a change that has already been applied. Clears the redo steps. */
    fun push(step: UndoStep) {
        undoSteps.addLast(step)
        while (undoSteps.size > capacity) undoSteps.removeFirst()
        redoSteps.clear()
        publish()
    }

    /** Drops the latest step without running it, e.g. when an empty item it added is discarded. */
    fun discardLatest() {
        undoSteps.removeLastOrNull()
        publish()
    }

    suspend fun undo(): UndoStep? {
        val step = undoSteps.removeLastOrNull() ?: return null
        step.undo()
        redoSteps.addLast(step)
        publish()
        return step
    }

    suspend fun redo(): UndoStep? {
        val step = redoSteps.removeLastOrNull() ?: return null
        step.redo()
        undoSteps.addLast(step)
        publish()
        return step
    }

    private fun publish() {
        _canUndo.value = undoSteps.isNotEmpty()
        _canRedo.value = redoSteps.isNotEmpty()
    }

    companion object {
        const val DEFAULT_CAPACITY = 50
    }
}
