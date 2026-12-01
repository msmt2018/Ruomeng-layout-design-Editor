package com.zerostudio.idea.designer.layoutlib.runtime

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.layoutlib.api.LayoutRenderEngine
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.layoutlib.api.RenderRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutRenderCoordinatorTest {
    @Test
    fun latestRevisionWinsWhenAnOlderRenderIsCancelled() = runTest {
        val engine = FakeRenderEngine()
        val coordinator = LayoutRenderCoordinator(
            engine = engine,
            parentScope = backgroundScope,
            debounceMillis = 0L,
            renderDispatcher = StandardTestDispatcher(testScheduler)
        )

        coordinator.submit(request(revision = 1L, delayMillis = 250L))
        runCurrent()
        coordinator.submit(request(revision = 2L, delayMillis = 5L))
        advanceUntilIdle()

        val state = coordinator.state.value
        assertTrue(state is RenderState.Ready)
        assertEquals(2L, (state as RenderState.Ready).frame.documentRevision.value)
        coordinator.close()
    }

    @Test
    fun olderDocumentRevisionIsRejected() = runTest {
        val engine = FakeRenderEngine()
        val coordinator = LayoutRenderCoordinator(
            engine = engine,
            parentScope = backgroundScope,
            debounceMillis = 0L,
            renderDispatcher = StandardTestDispatcher(testScheduler)
        )

        val latestId = coordinator.submit(request(revision = 8L, delayMillis = 1L))
        val rejectedId = coordinator.submit(request(revision = 7L, delayMillis = 1L))
        advanceUntilIdle()

        assertEquals(latestId, rejectedId)
        val state = coordinator.state.value as RenderState.Ready
        assertEquals(8L, state.frame.documentRevision.value)
        coordinator.close()
    }

    private fun request(revision: Long, delayMillis: Long) = RenderRequest(
        documentRevision = DocumentRevision(revision),
        xml = "<LinearLayout />",
        widthPx = delayMillis.coerceAtLeast(1).toInt(),
        heightPx = 1,
        densityDpi = 160,
        apiLevel = 36
    )

    private class FakeRenderEngine : LayoutRenderEngine {
        override suspend fun render(request: RenderRequest): RenderFrame {
            delay(request.widthPx.toLong())
            return RenderFrame(
                documentRevision = request.documentRevision,
                widthPx = 1,
                heightPx = 1,
                pixels = intArrayOf(0xFF000000.toInt()),
                viewInfo = emptyList(),
                renderDurationNanos = 1L
            )
        }

        override fun cancelObsoleteBefore(revision: DocumentRevision) = Unit
        override fun close() = Unit
    }
}
