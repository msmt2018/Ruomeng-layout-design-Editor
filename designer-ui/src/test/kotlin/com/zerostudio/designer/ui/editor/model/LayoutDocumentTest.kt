package com.zerostudio.designer.ui.editor.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutDocumentTest {
    @Test
    fun demoXmlReflectsCurrentDocumentTreeAndEscapesValues() {
        val document = demoLayoutDocument().copy(
            root = demoLayoutDocument().root.copy(
                children = demoLayoutDocument().root.children.map { node ->
                    if (node.id == "title") node.copy(
                        attributes = node.attributes + ("android:text" to "A & B <C>")
                    ) else node
                }
            )
        )

        val xml = document.toDemoXml()
        assertTrue(xml.contains("<androidx.constraintlayout.widget.ConstraintLayout"))
        assertTrue(xml.contains("android:text=\"A &amp; B &lt;C&gt;\""))
        assertTrue(xml.contains("<TextView"))
        assertTrue(xml.contains("</androidx.constraintlayout.widget.ConstraintLayout>"))
    }

    @Test
    fun treeHelpersFindNodesAndParentPositions() {
        val root = demoLayoutDocument().root
        assertEquals("title", root.findById("title")?.id)
        assertEquals("root" to 1, root.findNodeLocation("hero_image"))
        assertEquals(null, root.findNodeLocation("root"))
        assertEquals(null, root.findById("missing"))
    }

    @Test
    fun generatedAndDuplicatedIdsAreUniqueAcrossSubtrees() {
        val root = demoLayoutDocument().root
        val used = mutableSetOf<String>()
        fun collect(node: LayoutNode) {
            used += node.id
            node.children.forEach(::collect)
        }
        collect(root)

        val generated = nextNodeId(root)
        assertTrue(generated !in used)
        used += generated

        val duplicate = root.children.first().copyWithFreshIds(used)
        assertNotEquals(root.children.first().id, duplicate.id)
        assertTrue(duplicate.id in used)
        assertTrue(duplicate.children.all { it.id in used })
    }

}
