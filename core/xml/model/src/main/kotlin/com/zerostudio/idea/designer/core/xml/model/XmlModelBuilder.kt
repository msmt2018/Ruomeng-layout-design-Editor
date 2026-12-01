package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.parser.XmlParseResult
import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxKind
import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxNode

/**
 * Immutable editor-facing projection of the source-preserving XML syntax tree.
 *
 * The document snapshot remains authoritative. This projection retains all non-attribute syntax
 * nodes and diagnostics so editor features do not have to reconstruct PSI-like structure from text.
 */
object XmlModelBuilder {
    fun build(snapshot: XmlDocumentSnapshot, parsed: XmlParseResult): XmlModelTree {
        require(parsed.revision == snapshot.revision.value) {
            "Parse revision ${parsed.revision} does not match document revision ${snapshot.revision.value}."
        }

        val syntaxNodes = parsed.rootNodes.flatMap { root ->
            if (root.kind == XmlSyntaxKind.DOCUMENT) root.children else listOf(root)
        }
        val content = syntaxNodes.mapIndexedNotNull { index, node ->
            buildContent(snapshot.text, node, "/${segment(node)}[$index]")
        }
        return XmlModelTree(
            revision = parsed.revision,
            content = content,
            diagnostics = parsed.diagnostics.toList()
        )
    }

    private fun buildContent(
        source: String,
        node: XmlSyntaxNode,
        stableId: String
    ): XmlModelContent? {
        validateRange(source, node.rangeStart, node.rangeEndExclusive)
        return when (node.kind) {
            XmlSyntaxKind.DOCUMENT, XmlSyntaxKind.ATTRIBUTE -> null
            XmlSyntaxKind.ELEMENT -> buildElement(source, node, stableId)
            else -> XmlModelLeaf(
                stableId = stableId,
                kind = node.kind,
                text = source.substring(node.rangeStart, node.rangeEndExclusive),
                sourceStart = node.rangeStart,
                sourceEndExclusive = node.rangeEndExclusive
            )
        }
    }

    private fun buildElement(
        source: String,
        element: XmlSyntaxNode,
        stableId: String
    ): XmlModelNode {
        val attributes = element.children
            .filter { it.kind == XmlSyntaxKind.ATTRIBUTE }
            .map { attribute ->
                validateRange(source, attribute.rangeStart, attribute.rangeEndExclusive)
                XmlModelAttribute(
                    qualifiedName = attribute.name.orEmpty(),
                    value = readAttributeValue(
                        source,
                        attribute.rangeStart,
                        attribute.rangeEndExclusive
                    ),
                    sourceStart = attribute.rangeStart,
                    sourceEndExclusive = attribute.rangeEndExclusive
                )
            }

        val childIndexes = mutableMapOf<String, Int>()
        val children = element.children.mapNotNull { child ->
            if (child.kind == XmlSyntaxKind.ATTRIBUTE) return@mapNotNull null
            val segment = segment(child)
            val index = childIndexes.getOrDefault(segment, 0)
            childIndexes[segment] = index + 1
            buildContent(source, child, "$stableId/$segment[$index]")
        }

        return XmlModelNode(
            stableId = stableId,
            elementName = element.name.orEmpty(),
            attributes = attributes,
            children = children,
            sourceStart = element.rangeStart,
            sourceEndExclusive = element.rangeEndExclusive
        )
    }

    private fun segment(node: XmlSyntaxNode): String = when (node.kind) {
        XmlSyntaxKind.ELEMENT -> node.name ?: "element"
        else -> node.kind.name.lowercase()
    }

    private fun validateRange(source: String, start: Int, endExclusive: Int) {
        require(start in 0..source.length && endExclusive in start..source.length) {
            "Invalid syntax range [$start, $endExclusive) for source length ${source.length}."
        }
    }

    private fun readAttributeValue(source: String, start: Int, endExclusive: Int): String {
        val raw = source.substring(start, endExclusive)
        val equalsIndex = raw.indexOf('=')
        if (equalsIndex < 0) return ""
        val value = raw.substring(equalsIndex + 1).trim()
        if (value.length >= 2) {
            val first = value.first()
            val last = value.last()
            if ((first == '"' || first == '\'') && last == first) {
                return value.substring(1, value.length - 1)
            }
            if (first == '"' || first == '\'') return value.drop(1)
        }
        return value
    }
}
