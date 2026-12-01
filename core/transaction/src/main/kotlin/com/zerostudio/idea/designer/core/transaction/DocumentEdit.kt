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
    data class Rejected(val reason: String) : EditResult
}

object DocumentEditApplier {
    fun apply(snapshot: XmlDocumentSnapshot, edit: TextEdit): EditResult =
        applyAll(snapshot, listOf(edit))

    /**
     * Applies edits expressed in the same original-document coordinate space as one atomic
     * transaction. Descending offsets prevent earlier replacements from shifting later ranges.
     * The document revision advances exactly once after the complete transaction succeeds.
     */
    fun applyAll(snapshot: XmlDocumentSnapshot, edits: List<TextEdit>): EditResult {
        if (edits.isEmpty()) return EditResult.Rejected("A document transaction must contain at least one edit.")

        val staleEdit = edits.firstOrNull { it.expectedRevision != snapshot.revision }
        if (staleEdit != null) {
            return EditResult.RevisionConflict(staleEdit.expectedRevision, snapshot.revision)
        }

        for (edit in edits) {
            if (edit.start !in 0..snapshot.length || edit.endExclusive !in edit.start..snapshot.length) {
                return EditResult.Rejected(
                    "Invalid edit range [${edit.start}, ${edit.endExclusive}) for document length ${snapshot.length}."
                )
            }
        }

        val ascending = edits.sortedWith(compareBy<TextEdit> { it.start }.thenBy { it.endExclusive })
        for (index in 1 until ascending.size) {
            val previous = ascending[index - 1]
            val current = ascending[index]
            if (current.start == previous.start || current.start < previous.endExclusive) {
                return EditResult.Rejected(
                    "Overlapping or ambiguous edit ranges [${previous.start}, ${previous.endExclusive}) " +
                        "and [${current.start}, ${current.endExclusive})."
                )
            }
        }

        val updatedText = StringBuilder(snapshot.text)
        edits.sortedByDescending { it.start }.forEach { edit ->
            updatedText.replace(edit.start, edit.endExclusive, edit.replacement)
        }

        return EditResult.Applied(
            snapshot.copy(revision = snapshot.revision.next(), text = updatedText.toString())
        )
    }
}
