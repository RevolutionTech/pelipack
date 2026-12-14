package com.revolutiontech.pelipack.feature.editor.undo

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class UndoHistoryTest {
    private val log = mutableListOf<String>()

    private fun step(name: String) = undoStep(UndoKind.CHECK, undo = { log += "undo $name" }, redo = {
        log +=
            "redo $name"
    })

    @Test
    fun `E51 undo reverses steps newest first`() = runTest {
        val history = UndoHistory()
        history.push(step("a"))
        history.push(step("b"))

        history.undo()
        history.undo()

        assertThat(log).containsExactly("undo b", "undo a").inOrder()
        assertThat(history.canUndo.value).isFalse()
        assertThat(history.canRedo.value).isTrue()
    }

    @Test
    fun `E51 redo reapplies undone steps oldest first`() = runTest {
        val history = UndoHistory()
        history.push(step("a"))
        history.push(step("b"))
        history.undo()
        history.undo()

        history.redo()
        history.redo()

        assertThat(log).containsExactly("undo b", "undo a", "redo a", "redo b").inOrder()
        assertThat(history.canRedo.value).isFalse()
    }

    @Test
    fun `E53 a new change clears the redo steps`() = runTest {
        val history = UndoHistory()
        history.push(step("a"))
        history.undo()

        history.push(step("b"))

        assertThat(history.canRedo.value).isFalse()
        assertThat(history.redo()).isNull()
    }

    @Test
    fun `E53 history keeps only the newest steps up to capacity`() = runTest {
        val history = UndoHistory(capacity = 2)
        history.push(step("a"))
        history.push(step("b"))
        history.push(step("c"))

        while (history.undo() != null) Unit

        assertThat(log).containsExactly("undo c", "undo b").inOrder()
    }

    @Test
    fun `discardLatest drops a step without running it`() = runTest {
        val history = UndoHistory()
        history.push(step("a"))

        history.discardLatest()

        assertThat(history.canUndo.value).isFalse()
        assertThat(log).isEmpty()
    }

    @Test
    fun `undo and redo on an empty history do nothing`() = runTest {
        val history = UndoHistory()

        assertThat(history.undo()).isNull()
        assertThat(history.redo()).isNull()
    }
}
