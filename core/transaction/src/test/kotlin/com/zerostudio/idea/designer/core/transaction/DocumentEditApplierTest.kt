package com.zerostudio.idea.designer.core.transaction

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentEditApplierTest {
    @Test
    fun appliesMultipleEditsInOriginalCoordinateSpaceAndAdvancesRevisionOnce() {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(5), "<A>one</A><B>two</B>")
        val edits = listOf(
            TextEdit(snapshot.revision, 3, 6, "ONE"),
            TextEdit(snapshot.revision, 13, 16, "TWO")
        )

        val result = DocumentEditApplier.applyAll(snapshot, edits) as EditResult.Applied

        assertEquals("<A>ONE</A><B>TWO</B>", result.snapshot.text)
        assertEquals(DocumentRevision(6), result.snapshot.revision)
        assertEquals("<A>one</A><B>two</B>", snapshot.text)
    }

    @Test
    fun rejectsOverlappingEditsWithoutChangingSnapshot() {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(2), "abcdef")
        val result = DocumentEditApplier.applyAll(
            snapshot,
            listOf(
                TextEdit(snapshot.revision, 1, 4, "x"),
                TextEdit(snapshot.revision, 3, 5, "y")
            )
        )

        assertTrue(result is EditResult.Rejected)
        assertEquals("abcdef", snapshot.text)
        assertEquals(DocumentRevision(2), snapshot.revision)
    }

    @Test
    fun rejectsAmbiguousInsertionsAtTheSameOffset() {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(0), "abc")
        val result = DocumentEditApplier.applyAll(
            snapshot,
            listOf(
                TextEdit(snapshot.revision, 1, 1, "x"),
                TextEdit(snapshot.revision, 1, 1, "y")
            )
        )

        assertTrue(result is EditResult.Rejected)
    }

    @Test
    fun rejectsOutOfBoundsRangesInsteadOfThrowing() {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(0), "abc")
        val result = DocumentEditApplier.apply(
            snapshot,
            TextEdit(snapshot.revision, 1, 4, "x")
        )

        assertTrue(result is EditResult.Rejected)
    }

    @Test
    fun rejectsStaleRevisionBeforeApplyingAnyEdit() {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(3), "abc")
        val result = DocumentEditApplier.applyAll(
            snapshot,
            listOf(TextEdit(DocumentRevision(2), 0, 1, "A"))
        )

        assertEquals(
            EditResult.RevisionConflict(DocumentRevision(2), DocumentRevision(3)),
            result
        )
        assertEquals("abc", snapshot.text)
    }
}
