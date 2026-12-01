package com.zerostudio.idea.designer.core.xml.parser

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TolerantXmlParserTest {
    private val parser = TolerantXmlParser()

    @Test
    fun parsesNestedElementsAndAttributeSourceRanges() {
        val source = """<LinearLayout android:orientation="vertical"><TextView android:text='Hello' /></LinearLayout>"""
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(4), source))
        val document = result.rootNodes.single()

        assertEquals(4L, result.revision)
        assertEquals(XmlSyntaxKind.DOCUMENT, document.kind)
        val root = document.children.single()
        assertEquals("LinearLayout", root.name)
        assertEquals(source.indexOf("<LinearLayout"), root.rangeStart)
        assertEquals(source.length, root.rangeEndExclusive)
        assertEquals(XmlSyntaxKind.ATTRIBUTE, root.children.first().kind)
        assertEquals("android:orientation", root.children.first().name)
        assertTrue(result.diagnostics.isEmpty())
    }

    @Test
    fun keepsIncompleteEditorInputAndReportsUnclosedElements() {
        val source = "<LinearLayout><TextView android:text=\"hello\""
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(2), source))
        val document = result.rootNodes.single()

        assertEquals(source.length, document.rangeEndExclusive)
        assertEquals("LinearLayout", document.children.first().name)
        assertTrue(result.diagnostics.any { it.message.contains("Unterminated start tag") })
        assertTrue(result.diagnostics.any { it.message.contains("is not closed") })
    }

    @Test
    fun reportsUnmatchedClosingTagsWithoutDiscardingFollowingNodes() {
        val source = "<A></B><C/>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(1), source))
        val children = result.rootNodes.single().children

        val unclosedParent = children.single()
        assertEquals(XmlSyntaxKind.ELEMENT, unclosedParent.kind)
        assertEquals("A", unclosedParent.name)
        assertEquals(XmlSyntaxKind.ERROR, unclosedParent.children[0].kind)
        assertEquals("C", unclosedParent.children[1].name)
        assertTrue(result.diagnostics.any { it.message.contains("no matching start tag") })
    }

    @Test
    fun recognizesCommentsCdataAndProcessingInstructions() {
        val source = "<?xml version=\"1.0\"?><!-- note --><root><![CDATA[a < b]]></root>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val children = result.rootNodes.single().children

        assertEquals(XmlSyntaxKind.PROCESSING_INSTRUCTION, children[0].kind)
        assertEquals(XmlSyntaxKind.COMMENT, children[1].kind)
        assertEquals(XmlSyntaxKind.ELEMENT, children[2].kind)
        assertEquals(XmlSyntaxKind.CDATA, children[2].children.single().kind)
        assertTrue(result.diagnostics.isEmpty())
    }

    @Test
    fun reportsUnterminatedComment() {
        val source = "<root><!-- unfinished"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))

        assertTrue(result.diagnostics.any { it.message.contains("Unterminated XML comment") })
    }

    @Test
    fun parsesDoctypeInternalSubsetWithoutStoppingAtQuotedGreaterThan() {
        val source = "<!DOCTYPE layout [<!ENTITY label 'a > b'>]><layout/>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val children = result.rootNodes.single().children

        assertEquals(XmlSyntaxKind.DOCTYPE, children[0].kind)
        assertEquals(source.indexOf("<layout"), children[0].rangeEndExclusive)
        assertEquals(XmlSyntaxKind.ELEMENT, children[1].kind)
        assertTrue(result.diagnostics.isEmpty())
    }

    @Test
    fun reportsDuplicateAttributesAndKeepsBothSourceNodes() {
        val source = "<View id=\"first\" id=\"second\"/>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val attributes = result.rootNodes.single().children.single().children

        assertEquals(2, attributes.size)
        assertEquals("id", attributes[0].name)
        assertEquals("id", attributes[1].name)
        assertTrue(result.diagnostics.any { it.message.contains("Duplicate attribute 'id'") })
    }

    @Test
    fun reportsMultipleRootElementsAndTextOutsideTheRoot() {
        val source = "prefix<First/>middle<Second/>suffix"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val diagnostics = result.diagnostics

        assertEquals(2, result.rootNodes.single().children.count { it.kind == XmlSyntaxKind.ELEMENT })
        assertTrue(diagnostics.any { it.message.contains("only one root element") })
        assertEquals(3, diagnostics.count { it.message.contains("outside the root element") })
    }

    @Test
    fun reportsInvalidCommentAndUnterminatedCdataAndProcessingInstruction() {
        val invalidComment = "<root><!-- invalid -- comment --></root>"
        val commentResult = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), invalidComment))
        assertTrue(commentResult.diagnostics.any { it.message.contains("must not contain '--'") })

        val unterminatedCdata = "<root><![CDATA[unfinished"
        val cdataResult = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), unterminatedCdata))
        assertTrue(cdataResult.diagnostics.any { it.message.contains("Unterminated CDATA") })

        val unterminatedPi = "<root><?target unfinished"
        val piResult = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), unterminatedPi))
        assertTrue(piResult.diagnostics.any { it.message.contains("Unterminated processing instruction") })
        assertDiagnosticRangesAreValid(invalidComment, commentResult.diagnostics)
        assertDiagnosticRangesAreValid(unterminatedCdata, cdataResult.diagnostics)
        assertDiagnosticRangesAreValid(unterminatedPi, piResult.diagnostics)
    }

    @Test
    fun reportsUnterminatedDoctypeEvenWhenTheSourceEndsInsideAQuote() {
        val source = "<!DOCTYPE root [<!ENTITY value 'unfinished>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))

        assertTrue(result.diagnostics.any { it.message.contains("Unterminated DOCTYPE") })
        assertDiagnosticRangesAreValid(source, result.diagnostics)
    }

    @Test
    fun closesUnclosedDescendantsWhenAnAncestorClosingTagIsEncountered() {
        val source = "<A><B><C/></A>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val a = result.rootNodes.single().children.single()
        val b = a.children.single()

        assertEquals(source.indexOf("</A>"), b.rangeEndExclusive)
        assertEquals(source.length, a.rangeEndExclusive)
        assertTrue(result.diagnostics.any { it.message.contains("Element <B> is not closed") })
    }

    @Test
    fun preservesTextAndLeafNodeSourceRanges() {
        val source = "<?xml version=\"1.0\"?>\n<!--x--><root>hello<![CDATA[ world ]]></root>"
        val result = parser.parse(XmlDocumentSnapshot(DocumentRevision(0), source))
        val documentChildren = result.rootNodes.single().children
        val root = documentChildren.single { it.kind == XmlSyntaxKind.ELEMENT }
        val text = root.children.first { it.kind == XmlSyntaxKind.TEXT }
        val cdata = root.children.first { it.kind == XmlSyntaxKind.CDATA }

        assertEquals("hello", source.substring(text.rangeStart, text.rangeEndExclusive))
        assertEquals("<![CDATA[ world ]]>", source.substring(cdata.rangeStart, cdata.rangeEndExclusive))
        assertTrue(result.diagnostics.isEmpty())
    }

    private fun assertDiagnosticRangesAreValid(
        source: String,
        diagnostics: List<XmlDiagnostic>
    ) {
        diagnostics.forEach { diagnostic ->
            assertTrue(diagnostic.rangeStart in 0..source.length)
            assertTrue(diagnostic.rangeEndExclusive in diagnostic.rangeStart..source.length)
        }
    }

}
