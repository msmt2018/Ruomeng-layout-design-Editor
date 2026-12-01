package com.zerostudio.idea.designer.editor.xml

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.transaction.EditResult
import com.zerostudio.idea.designer.core.transaction.HistoryResult
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class XmlEditorSessionTest {
    @Test
    fun parsesInitialDocumentAndTracksReplaceUndoRedo() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val session = XmlEditorSession(
            initialText = "<root/>",
            parseDispatcher = dispatcher,
            parentContext = coroutineContext
        )
        try {
            runCurrent()
            assertEquals(0L, session.state.value.model?.revision)

            val replaced = session.replaceText("<root><TextView/></root>")
            assertTrue(replaced is EditResult.Applied)
            runCurrent()
            assertEquals(1L, session.state.value.snapshot.revision.value)
            assertEquals("TextView", session.state.value.model?.roots?.single()?.elementChildren?.single()?.elementName)
            assertTrue(session.state.value.canUndo)

            assertTrue(session.undo() is HistoryResult.Applied)
            runCurrent()
            assertEquals("<root/>", session.state.value.snapshot.text)
            assertEquals(2L, session.state.value.model?.revision)

            assertTrue(session.redo() is HistoryResult.Applied)
            runCurrent()
            assertEquals("<root><TextView/></root>", session.state.value.snapshot.text)
            assertEquals(3L, session.state.value.model?.revision)
        } finally {
            session.close()
        }
    }

    @Test
    fun cancelsSupersededParseRequestsAndPublishesOnlyLatestRevision() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val session = XmlEditorSession(
            initialText = "<root/>",
            parseDispatcher = dispatcher,
            parentContext = coroutineContext
        )
        try {
            session.replaceText("<root><First/></root>")
            session.replaceText("<root><Latest/></root>")
            runCurrent()

            val state = session.state.value
            assertEquals("<root><Latest/></root>", state.snapshot.text)
            assertEquals("Latest", state.model?.roots?.single()?.elementChildren?.single()?.elementName)
            assertEquals(state.snapshot.revision.value, state.model?.revision)
            assertFalse(state.isParsing)
        } finally {
            session.close()
        }
    }

    @Test
    fun resetUsesMonotonicRevisionAndReparsesExternalSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val session = XmlEditorSession(
            initialText = "<root/>",
            parseDispatcher = dispatcher,
            parentContext = coroutineContext
        )
        try {
            runCurrent()
            val reset = session.reset(XmlDocumentSnapshot(DocumentRevision(0), "<Button/>"))
            runCurrent()

            assertEquals(DocumentRevision(1), reset.revision)
            assertEquals("<Button/>", session.state.value.snapshot.text)
            assertEquals("Button", session.state.value.model?.roots?.single()?.elementName)
            assertFalse(session.state.value.canUndo)
            assertFalse(session.state.value.canRedo)
        } finally {
            session.close()
        }
    }

    @Test
    fun noOpReplacementAfterCloseIsRejected() = runTest {
        val session = XmlEditorSession("<root/>")
        session.close()
        try {
            session.replaceText("<root/>")
            throw AssertionError("Expected closed session to reject replacement.")
        } catch (expected: IllegalStateException) {
            assertNotNull(expected.message)
        }
    }

    @Test
    fun reportsParserFailuresWithoutSwallowingCancellation() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val session = XmlEditorSession(
            initialText = "<root/>",
            parser = { throw IllegalStateException("parser failure") },
            parseDispatcher = dispatcher,
            parentContext = coroutineContext
        )
        try {
            runCurrent()
            assertNotNull(session.state.value.parseFailure)
            assertEquals("<root/>", session.state.value.snapshot.text)
            assertFalse(session.state.value.isParsing)
        } finally {
            session.close()
        }
    }
}
