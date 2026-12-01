package com.zerostudio.idea.designer.core.transaction

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot

data class TextEdit(
    val expectedRevision: DocumentRevision,
    val start: Int,
    val endExclusive: Int,
    val replacement: String
)

sealed interface EditResult {
    data class Applied(val snapshot: XmlDocumentSnapshot) : EditResult
    data class RevisionConflict(val expected: DocumentRevision, val actual: DocumentRevision) : EditResult
}

object DocumentEditApplier {
    fun apply(snapshot: XmlDocumentSnapshot, edit: TextEdit): EditResult {
        if (snapshot.revision != edit.expectedRevision) {
            return EditResult.RevisionConflict(edit.expectedRevision, snapshot.revision)
        }
        return EditResult.Applied(snapshot.replace(edit.start, edit.endExclusive, edit.replacement))
    }
}
