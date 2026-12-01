package com.zerostudio.idea.designer.core.xml.document

import com.zerostudio.idea.designer.core.common.DocumentRevision

data class XmlDocumentSnapshot(
    val revision: DocumentRevision,
    val text: String
) {
    val length: Int get() = text.length

    fun replace(start: Int, endExclusive: Int, replacement: String): XmlDocumentSnapshot {
        require(start in 0..text.length)
        require(endExclusive in start..text.length)
        return copy(
            revision = revision.next(),
            text = buildString(text.length - (endExclusive - start) + replacement.length) {
                append(text, 0, start)
                append(replacement)
                append(text, endExclusive, text.length)
            }
        )
    }
}
