package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.parser.TolerantXmlParser
import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class XmlModelBuilderTest {
    private val parser = TolerantXmlParser()

    @Test
    fun buildsNestedElementTreeAndPreservesRawAttributeValuesAndRanges() {
        val source = """<LinearLayout android:orientation="vertical"><TextView android:text='A &amp; B' /></LinearLayout>"""
        val snapshot = XmlDocumentSnapshot(DocumentRevision(7), source)
        val model = XmlModelBuilder.build(snapshot, parser.parse(snapshot))

        assertEquals(7L, model.revision)
        val root = model.roots.single()
        assertEquals("LinearLayout", root.elementName)
        assertEquals("/LinearLayout[0]", root.stableId)
        assertEquals(source.indexOf("<LinearLayout"), root.sourceStart)
        assertEquals(source.length, root.sourceEndExclusive)

        val orientation = root.attributes.single()
        assertEquals("android:orientation", orientation.qualifiedName)
        assertEquals("vertical", orientation.value)
        assertEquals(
            "android:orientation=\"vertical\"",
            source.substring(orientation.sourceStart, orientation.sourceEndExclusive)
        )

        val child = root.elementChildren.single()
        assertEquals("TextView", child.elementName)
        assertEquals("A &amp; B", child.attributes.single().value)
        assertTrue(child.stableId.startsWith(root.stableId))
    }

    @Test
    fun keepsIncompleteAttributeValueWithoutInventingClosingQuote() {
        val source = """<TextView android:text="unfinished"""
        val snapshot = XmlDocumentSnapshot(DocumentRevision(1), source)
        val model = XmlModelBuilder.build(snapshot, parser.parse(snapshot))

        assertEquals("unfinished", model.roots.single().attributes.single().value)
    }

    @Test
    fun retainsAllPsiLikeContentNodesAndParserDiagnostics() {
        val source = "<root><!--note-->text<![CDATA[data]]><?target value?><child/></root>"
        val snapshot = XmlDocumentSnapshot(DocumentRevision(3), source)
        val parsed = parser.parse(snapshot)
        val model = XmlModelBuilder.build(snapshot, parsed)
        val root = model.roots.single()

        assertEquals(
            listOf(XmlSyntaxKind.COMMENT, XmlSyntaxKind.TEXT, XmlSyntaxKind.CDATA,
                XmlSyntaxKind.PROCESSING_INSTRUCTION, XmlSyntaxKind.ELEMENT),
            root.children.map { if (it is XmlModelLeaf) it.kind else XmlSyntaxKind.ELEMENT }
        )
        assertEquals(parsed.diagnostics, model.diagnostics)
        val comment = root.children.first() as XmlModelLeaf
        assertEquals("<!--note-->", comment.text)
    }

    @Test
    fun retainsDocumentLevelCommentsAndDoctype() {
        val source = "<!--header--><!DOCTYPE root><root/>"
        val snapshot = XmlDocumentSnapshot(DocumentRevision(0), source)
        val model = XmlModelBuilder.build(snapshot, parser.parse(snapshot))

        assertEquals(1, model.roots.size)
        assertEquals(listOf(XmlSyntaxKind.COMMENT, XmlSyntaxKind.DOCTYPE),
            model.content.filterIsInstance<XmlModelLeaf>().map { it.kind })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsStaleParseResults() {
        val old = XmlDocumentSnapshot(DocumentRevision(1), "<View/>")
        val newer = XmlDocumentSnapshot(DocumentRevision(2), "<View/>")
        XmlModelBuilder.build(newer, parser.parse(old))
    }
}
