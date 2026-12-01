package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.parser.XmlParseResult
import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxKind
import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxNode

/**
 * Immutable, editor-facing projection of the XML syntax tree.
 *
 * The source snapshot remains authoritative. Attribute values are kept verbatim (including entity
 * references) so that a later serializer or renderer can apply Android resource semantics without
 * losing the user's source representation.
 */
data class XmlModelTree(
    val revision: Long,
    val roots: List<XmlModelNode>
)

object XmlModelBuilder {
    /**
     * Builds the element model only when the parse result belongs to [snapshot].
     *
     * [stableId] values are structural paths. They are deterministic for an unchanged sibling
     * ordering; a later reconciliation layer is responsible for carrying IDs across edits.
     */
    fun build(snapshot: XmlDocumentSnapshot, parsed: XmlParseResult): XmlModelTree {
        require(parsed.revision == snapshot.revision.value) {
            "Parse revision ${parsed.revision} does not match document revision ${snapshot.revision.value}."
        }

        val roots = parsed.rootNodes
            .flatMap { it.children }
            .filter { it.kind == XmlSyntaxKind.ELEMENT }
            .mapIndexed { index, node ->
                buildElement(snapshot.text, node, "/${node.name}[$index]")
            }
        return XmlModelTree(revision = parsed.revision, roots = roots)
    }

    private fun buildElement(
        source: String,
        element: XmlSyntaxNode,
        stableId: String
    ): XmlModelNode {
        val attributes = element.children
            .filter { it.kind == XmlSyntaxKind.ATTRIBUTE }
            .mapNotNull { attribute ->
                val start = attribute.rangeStart
                val end = attribute.rangeEndExclusive
                if (start !in 0..source.length || end !in start..source.length) return@mapNotNull null
                XmlModelAttribute(
                    qualifiedName = attribute.name.orEmpty(),
                    value = readAttributeValue(source, start, end),
                    sourceStart = start,
                    sourceEndExclusive = end
                )
            }

        val childElements = element.children.filter { it.kind == XmlSyntaxKind.ELEMENT }
        val children = childElements.mapIndexed { index, child ->
            buildElement(source, child, "$stableId/${child.name}[$index]")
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
