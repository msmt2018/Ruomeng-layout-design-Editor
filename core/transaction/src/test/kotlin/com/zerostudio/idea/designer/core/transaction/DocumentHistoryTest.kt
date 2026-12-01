package com.zerostudio.idea.designer.core.transaction

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentHistoryTest {
    @Test
    fun appliesUndoAndRedoWhileKeepingRevisionMonotonic() {
        val history = DocumentHistory(XmlDocumentSnapshot(DocumentRevision(10), "<A/>"))

        val applied = history.apply(
            "Rename element",
            listOf(TextEdit(history.snapshot.revision, 1, 2, "B"))
        ) as EditResult.Applied

        assertEquals("<B/>", applied.snapshot.text)
        assertEquals(DocumentRevision(11), applied.snapshot.revision)
        assertTrue(history.canUndo)

        val undone = history.undo() as HistoryResult.Applied
        assertEquals("Rename element", undone.commandLabel)
        assertEquals("<A/>", undone.snapshot.text)
        assertEquals(DocumentRevision(12), undone.snapshot.revision)
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)

        val redone = history.redo() as HistoryResult.Applied
        assertEquals("<B/>", redone.snapshot.text)
        assertEquals(DocumentRevision(13), redone.snapshot.revision)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun newEditAfterUndoClearsRedoHistory() {
        val history = DocumentHistory(XmlDocumentSnapshot(DocumentRevision(0), "abc"))
        history.apply("First", listOf(TextEdit(history.snapshot.revision, 0, 1, "A")))
        history.undo()

        history.apply("Second", listOf(TextEdit(history.snapshot.revision, 1, 2, "B")))

        assertFalse(history.canRedo)
        assertEquals("aBc", history.snapshot.text)
    }

    @Test
    fun rejectedTransactionDoesNotChangeSnapshotOrHistory() {
        val initial = XmlDocumentSnapshot(DocumentRevision(4), "abc")
        val history = DocumentHistory(initial)
        val result = history.apply(
            "Invalid",
            listOf(TextEdit(DocumentRevision(3), 0, 1, "A"))
        )

        assertTrue(result is EditResult.RevisionConflict)
        assertEquals(initial, history.snapshot)
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun boundsUndoHistoryAndDropsOldestCommands() {
        val history = DocumentHistory(XmlDocumentSnapshot(DocumentRevision(0), "abc"), maxEntries = 2)
        repeat(3) { index ->
            val current = history.snapshot
            history.apply(
                "Edit $index",
                listOf(TextEdit(current.revision, index, index + 1, "x"))
            )
        }

        assertTrue(history.canUndo)
        history.undo()
        history.undo()
        assertFalse(history.canUndo)
        assertEquals("xbc", history.snapshot.text)
    }

    @Test
    fun resetInvalidatesHistoryAndDoesNotRewindRevision() {
        val history = DocumentHistory(XmlDocumentSnapshot(DocumentRevision(0), "abc"))
        history.apply("Edit", listOf(TextEdit(history.snapshot.revision, 0, 1, "A")))
        history.undo()
        val reset = history.reset(XmlDocumentSnapshot(DocumentRevision(1), "external"))

        assertEquals("external", reset.text)
        assertEquals(DocumentRevision(3), reset.revision)
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertEquals(HistoryResult.Unavailable, history.undo())
        assertEquals(HistoryResult.Unavailable, history.redo())
    }
}
