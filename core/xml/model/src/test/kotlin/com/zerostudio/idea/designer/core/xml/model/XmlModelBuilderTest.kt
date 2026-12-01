package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.parser.TolerantXmlParser
import org.junit.Assert.assertEquals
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
        assertEquals("android:orientation=\"vertical\"",
            source.substring(orientation.sourceStart, orientation.sourceEndExclusive))

        val child = root.children.single()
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

    @Test(expected = IllegalArgumentException::class)
    fun rejectsStaleParseResults() {
        val old = XmlDocumentSnapshot(DocumentRevision(1), "<View/>")
        val newer = XmlDocumentSnapshot(DocumentRevision(2), "<View/>")
        XmlModelBuilder.build(newer, parser.parse(old))
    }
}
