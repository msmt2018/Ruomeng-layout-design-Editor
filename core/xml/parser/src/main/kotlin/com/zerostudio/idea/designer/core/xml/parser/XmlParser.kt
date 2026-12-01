package com.zerostudio.idea.designer.core.xml.parser

import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot

/**
 * Platform-neutral parser contract. Implementations must support incomplete editor documents,
 * source ranges and incremental updates; a platform DOM parser alone is not a compatible backend.
 */
fun interface XmlParser {
    fun parse(snapshot: XmlDocumentSnapshot): XmlParseResult
}

data class XmlParseResult(
    val revision: Long,
    val rootNodes: List<XmlSyntaxNode>,
    val diagnostics: List<XmlDiagnostic>
)

data class XmlSyntaxNode(
    val kind: XmlSyntaxKind,
    val name: String?,
    val rangeStart: Int,
    val rangeEndExclusive: Int,
    val children: List<XmlSyntaxNode> = emptyList()
)

enum class XmlSyntaxKind {
    DOCUMENT, ELEMENT, ATTRIBUTE, TEXT, COMMENT, CDATA, PROCESSING_INSTRUCTION, DOCTYPE, ERROR
}

data class XmlDiagnostic(
    val message: String,
    val rangeStart: Int,
    val rangeEndExclusive: Int,
    val severity: Severity
) {
    enum class Severity { INFO, WARNING, ERROR }
}
