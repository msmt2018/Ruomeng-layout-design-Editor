package com.zerostudio.idea.designer.core.xml.model

import com.zerostudio.idea.designer.core.xml.parser.XmlSyntaxKind

/**
 * Every source-backed XML node that is relevant to editor structure.
 *
 * Element children include text, comments, CDATA, processing instructions and recoverable errors;
 * attributes remain a dedicated ordered collection on their owning element.
 */
sealed interface XmlModelContent {
    val stableId: String
    val sourceStart: Int
    val sourceEndExclusive: Int
}

data class XmlModelNode(
    override val stableId: String,
    val elementName: String,
    val attributes: List<XmlModelAttribute>,
    val children: List<XmlModelContent>,
    override val sourceStart: Int,
    override val sourceEndExclusive: Int
) : XmlModelContent {
    val elementChildren: List<XmlModelNode>
        get() = children.filterIsInstance<XmlModelNode>()
}

data class XmlModelLeaf(
    override val stableId: String,
    val kind: XmlSyntaxKind,
    /** Exact source text, including delimiters for comments, CDATA, PI and DOCTYPE. */
    val text: String,
    override val sourceStart: Int,
    override val sourceEndExclusive: Int
) : XmlModelContent {
    init {
        require(kind !in setOf(XmlSyntaxKind.DOCUMENT, XmlSyntaxKind.ELEMENT, XmlSyntaxKind.ATTRIBUTE)) {
            "XmlModelLeaf cannot represent $kind."
        }
    }
}

data class XmlModelAttribute(
    val qualifiedName: String,
    /** Raw source value; entity references and incomplete quotes are not normalized. */
    val value: String,
    val sourceStart: Int,
    val sourceEndExclusive: Int
)

data class XmlModelTree(
    val revision: Long,
    /** Ordered document-level syntax, including comments and whitespace text. */
    val content: List<XmlModelContent>,
    val diagnostics: List<com.zerostudio.idea.designer.core.xml.parser.XmlDiagnostic>
) {
    val roots: List<XmlModelNode>
        get() = content.filterIsInstance<XmlModelNode>()
}
