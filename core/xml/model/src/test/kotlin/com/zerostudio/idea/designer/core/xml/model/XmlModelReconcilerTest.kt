package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.parser.TolerantXmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XmlModelReconcilerTest {
    private val parser = TolerantXmlParser()

    private fun model(revision: Long, source: String): XmlModelTree {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(revision.toInt()), source)
        return XmlModelBuilder.build(snapshot, parser.parse(snapshot))
    }

    @Test
    fun preservesExplicitlyIdentifiedNodesWhenNewSiblingIsInsertedBeforeThem() {
        val previous = model(
            1,
            "<root><TextView android:id=\"@+id/target\" android:text=\"old\"/><TextView android:id=\"@+id/other\"/></root>"
        )
        val next = model(
            2,
            "<root><TextView android:id=\"@+id/new\"/><TextView android:id=\"@+id/target\" android:text=\"new\"/><TextView android:id=\"@+id/other\"/></root>"
        )
        val oldChildren = previous.roots.single().elementChildren
        val reconciled = XmlModelReconciler.reconcile(previous, next)
        val newChildren = reconciled.roots.single().elementChildren

        assertEquals(oldChildren[0].stableId, newChildren[1].stableId)
        assertEquals(oldChildren[1].stableId, newChildren[2].stableId)
        assertNotEquals(oldChildren[0].stableId, newChildren[0].stableId)
        assertEquals("new", newChildren[1].attributes.first { it.qualifiedName == "android:text" }.value)
    }

    @Test
    fun preservesTextNodeIdentityWhenItsContentsChange() {
        val previous = model(4, "<root>before</root>")
        val next = model(5, "<root>after</root>")
        val oldText = previous.roots.single().children.single() as XmlModelLeaf
        val reconciled = XmlModelReconciler.reconcile(previous, next)
        val newText = reconciled.roots.single().children.single() as XmlModelLeaf

        assertEquals(oldText.stableId, newText.stableId)
        assertEquals("after", newText.text)
    }

    @Test
    fun keepsNewDiagnosticsAndSourceRangesAfterReconciliation() {
        val previous = model(1, "<root/>")
        val next = model(2, "<root><child></root>")
        val reconciled = XmlModelReconciler.reconcile(previous, next)

        assertEquals(next.diagnostics, reconciled.diagnostics)
        assertEquals(2L, reconciled.revision)
        assertTrue(reconciled.roots.single().sourceEndExclusive <=
            next.roots.single().sourceEndExclusive)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsOutOfOrderDocumentRevisions() {
        XmlModelReconciler.reconcile(model(3, "<root/>"), model(2, "<root/>"))
    }
}
