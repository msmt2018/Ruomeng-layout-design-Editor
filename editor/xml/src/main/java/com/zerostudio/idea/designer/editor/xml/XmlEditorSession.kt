package com.zerostudio.idea.designer.editor.xml

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.transaction.DocumentHistory
import com.zerostudio.idea.designer.core.transaction.EditResult
import com.zerostudio.idea.designer.core.transaction.HistoryResult
import com.zerostudio.idea.designer.core.transaction.TextEdit
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.model.XmlModelBuilder
import com.zerostudio.idea.designer.core.xml.model.XmlModelReconciler
import com.zerostudio.idea.designer.core.xml.model.XmlModelTree
import com.zerostudio.idea.designer.core.xml.parser.TolerantXmlParser
import com.zerostudio.idea.designer.core.xml.parser.XmlDiagnostic
import com.zerostudio.idea.designer.core.xml.parser.XmlParseResult
import com.zerostudio.idea.designer.core.xml.parser.XmlParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

data class XmlEditorState(
    val snapshot: XmlDocumentSnapshot,
    val model: XmlModelTree? = null,
    val diagnostics: List<XmlDiagnostic> = emptyList(),
    val isParsing: Boolean = false,
    val parseFailure: Throwable? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

/**
 * Owns one editable XML document and coordinates atomic edits, bounded history and parsing.
 * The immutable snapshot is authoritative; the model and diagnostics are revision-scoped projections.
 */
class XmlEditorSession(
    initialText: String,
    private val parser: XmlParser = TolerantXmlParser(),
    private val parseDispatcher: CoroutineDispatcher = Dispatchers.Default,
    parentContext: CoroutineContext = Dispatchers.Default,
    historyCapacity: Int = 50
) : AutoCloseable {
    private val history = DocumentHistory(
        initialSnapshot = XmlDocumentSnapshot(DocumentRevision(0), initialText),
        maxEntries = historyCapacity
    )
    private val lock = Any()
    private val childJob = SupervisorJob(parentContext[Job])
    private val scope = CoroutineScope(parentContext + childJob)
    private val mutableState = MutableStateFlow(XmlEditorState(history.snapshot))
    private var parseJob: Job? = null
    private var parseSequence = 0L
    private var closed = false
    private var lastModel: XmlModelTree? = null

    val state: StateFlow<XmlEditorState> = mutableState.asStateFlow()

    init {
        synchronized(lock) { scheduleParseLocked(history.snapshot) }
    }

    fun apply(label: String, edits: List<TextEdit>): EditResult = synchronized(lock) {
        check(!closed) { "XML editor session is closed." }
        val result = history.apply(label, edits)
        if (result is EditResult.Applied) scheduleParseLocked(result.snapshot)
        result
    }

    /** Converts a complete text-field value into one minimal contiguous source edit. */
    fun replaceText(newText: String, label: String = "Edit XML"): EditResult = synchronized(lock) {
        check(!closed) { "XML editor session is closed." }
        val current = history.snapshot
        if (newText == current.text) return@synchronized EditResult.Applied(current)

        var prefix = 0
        val sharedLength = minOf(current.text.length, newText.length)
        while (prefix < sharedLength && current.text[prefix] == newText[prefix]) prefix++

        var suffix = 0
        while (
            suffix < current.text.length - prefix &&
            suffix < newText.length - prefix &&
            current.text[current.text.length - suffix - 1] == newText[newText.length - suffix - 1]
        ) {
            suffix++
        }

        val result = history.apply(
            label,
            listOf(
                TextEdit(
                    expectedRevision = current.revision,
                    start = prefix,
                    endExclusive = current.text.length - suffix,
                    replacement = newText.substring(prefix, newText.length - suffix)
                )
            )
        )
        if (result is EditResult.Applied) scheduleParseLocked(result.snapshot)
        result
    }

    fun undo(): HistoryResult = synchronized(lock) {
        check(!closed) { "XML editor session is closed." }
        val result = history.undo()
        if (result is HistoryResult.Applied) scheduleParseLocked(result.snapshot)
        result
    }

    fun redo(): HistoryResult = synchronized(lock) {
        check(!closed) { "XML editor session is closed." }
        val result = history.redo()
        if (result is HistoryResult.Applied) scheduleParseLocked(result.snapshot)
        result
    }

    fun reset(snapshot: XmlDocumentSnapshot): XmlDocumentSnapshot = synchronized(lock) {
        check(!closed) { "XML editor session is closed." }
        lastModel = null
        history.reset(snapshot).also(::scheduleParseLocked)
    }

    private fun scheduleParseLocked(snapshot: XmlDocumentSnapshot) {
        parseJob?.cancel()
        val requestSequence = ++parseSequence
        mutableState.value = XmlEditorState(
            snapshot = snapshot,
            isParsing = true,
            canUndo = history.canUndo,
            canRedo = history.canRedo
        )
        parseJob = scope.launch(parseDispatcher) {
            try {
                val parsed: XmlParseResult = parser.parse(snapshot)
                currentCoroutineContext().ensureActive()
                val candidate = XmlModelBuilder.build(snapshot, parsed)
                synchronized(lock) {
                    if (
                        !closed &&
                        requestSequence == parseSequence &&
                        history.snapshot.revision == snapshot.revision
                    ) {
                        val previous = lastModel
                        val reconciled = if (
                            previous != null && previous.revision <= candidate.revision
                        ) {
                            XmlModelReconciler.reconcile(previous, candidate)
                        } else {
                            candidate
                        }
                        lastModel = reconciled
                        mutableState.value = XmlEditorState(
                            snapshot = snapshot,
                            model = reconciled,
                            diagnostics = parsed.diagnostics,
                            isParsing = false,
                            canUndo = history.canUndo,
                            canRedo = history.canRedo
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                synchronized(lock) {
                    if (
                        !closed &&
                        requestSequence == parseSequence &&
                        history.snapshot.revision == snapshot.revision
                    ) {
                        lastModel = null
                        mutableState.value = mutableState.value.copy(
                            model = null,
                            diagnostics = emptyList(),
                            isParsing = false,
                            parseFailure = failure,
                            canUndo = history.canUndo,
                            canRedo = history.canRedo
                        )
                    }
                }
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            if (closed) return
            closed = true
            parseSequence++
            parseJob?.cancel()
            parseJob = null
        }
        scope.cancel()
    }
}
