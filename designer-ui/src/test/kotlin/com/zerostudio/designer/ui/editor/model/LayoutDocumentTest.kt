package com.zerostudio.designer.ui.editor.model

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
}
