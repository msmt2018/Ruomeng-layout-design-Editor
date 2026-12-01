package com.zerostudio.idea.designer.core.transaction

import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot

sealed interface HistoryResult {
    data class Applied(
        val snapshot: XmlDocumentSnapshot,
        val commandLabel: String
    ) : HistoryResult

    data object Unavailable : HistoryResult
}

/**
 * Bounded, thread-safe undo/redo history for immutable XML document snapshots.
 *
 * Undo and redo restore document text but always advance the revision. Revisions therefore remain
 * monotonic and stale parser/render results cannot become current again after an undo.
 *
 * Each entry stores one restore point rather than both sides of a command. The current snapshot
 * supplies the opposite side when an entry moves between the undo and redo stacks.
 */
class DocumentHistory(
    initialSnapshot: XmlDocumentSnapshot,
    private val maxEntries: Int = 50
) {
    private data class Entry(
        val label: String,
        val restoreText: String
    )

    private val lock = Any()
    private val undoEntries = ArrayDeque<Entry>()
    private val redoEntries = ArrayDeque<Entry>()
    private var current = initialSnapshot

    init {
        require(maxEntries > 0) { "History capacity must be greater than zero." }
    }

    val snapshot: XmlDocumentSnapshot
        get() = synchronized(lock) { current }

    val canUndo: Boolean
        get() = synchronized(lock) { undoEntries.isNotEmpty() }

    val canRedo: Boolean
        get() = synchronized(lock) { redoEntries.isNotEmpty() }

    fun apply(label: String, edits: List<TextEdit>): EditResult = synchronized(lock) {
        require(label.isNotBlank()) { "A document command must have a non-blank label." }
        val result = DocumentEditApplier.applyAll(current, edits)
        if (result is EditResult.Applied) {
            if (result.snapshot.text != current.text) {
                undoEntries.addLast(Entry(label = label, restoreText = current.text))
                while (undoEntries.size > maxEntries) {
                    undoEntries.removeFirst()
                }
                redoEntries.clear()
            }
            current = result.snapshot
        }
        result
    }

    fun undo(): HistoryResult = synchronized(lock) {
        val entry = undoEntries.removeLastOrNull() ?: return@synchronized HistoryResult.Unavailable
        redoEntries.addLast(Entry(label = entry.label, restoreText = current.text))
        current = current.copy(
            revision = current.revision.next(),
            text = entry.restoreText
        )
        HistoryResult.Applied(current, entry.label)
    }

    fun redo(): HistoryResult = synchronized(lock) {
        val entry = redoEntries.removeLastOrNull() ?: return@synchronized HistoryResult.Unavailable
        undoEntries.addLast(Entry(label = entry.label, restoreText = current.text))
        current = current.copy(
            revision = current.revision.next(),
            text = entry.restoreText
        )
        HistoryResult.Applied(current, entry.label)
    }

    /**
     * Replaces the document after an external edit and invalidates history based on old text.
     * If the supplied revision is not newer, a fresh revision is allocated locally.
     */
    fun reset(snapshot: XmlDocumentSnapshot): XmlDocumentSnapshot = synchronized(lock) {
        val revision = if (snapshot.revision.value > current.revision.value) {
            snapshot.revision
        } else {
            current.revision.next()
        }
        current = snapshot.copy(revision = revision)
        undoEntries.clear()
        redoEntries.clear()
        current
    }
}
