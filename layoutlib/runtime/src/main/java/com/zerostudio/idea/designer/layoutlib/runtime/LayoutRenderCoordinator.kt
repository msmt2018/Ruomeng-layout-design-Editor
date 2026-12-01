package com.zerostudio.idea.designer.layoutlib.runtime

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.layoutlib.api.LayoutRenderEngine
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.layoutlib.api.RenderRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

sealed interface RenderState {
    data object Idle : RenderState
    data class Scheduled(val revision: DocumentRevision, val requestId: Long) : RenderState
    data class Rendering(val revision: DocumentRevision, val requestId: Long) : RenderState
    data class Ready(val frame: RenderFrame, val requestId: Long) : RenderState
    data class Failed(
        val revision: DocumentRevision,
        val requestId: Long,
        val cause: Throwable
    ) : RenderState
}

/**
 * Debounces editor changes, serializes access to the Layoutlib engine and prevents stale
 * render results from replacing a newer document/device preview request.
 */
class LayoutRenderCoordinator(
    private val engine: LayoutRenderEngine,
    parentScope: CoroutineScope,
    private val debounceMillis: Long = 120L,
    private val renderDispatcher: CoroutineDispatcher = Dispatchers.Default
) : AutoCloseable {
    private val monitor = Any()
    private val renderMutex = Mutex()
    private val childJob = SupervisorJob(parentScope.coroutineContext[Job])
    private val scope = CoroutineScope(parentScope.coroutineContext + childJob)
    private val mutableState = MutableStateFlow<RenderState>(RenderState.Idle)

    val state: StateFlow<RenderState> = mutableState.asStateFlow()

    private var pendingJob: Job? = null
    private var latestRevision: DocumentRevision? = null
    private var latestRequestId = 0L
    private var closed = false

    init {
        require(debounceMillis >= 0L) { "Debounce duration cannot be negative." }
    }

    /**
     * Returns the request id. A request older than the latest accepted document revision is
     * ignored and returns the current request id.
     */
    fun submit(request: RenderRequest): Long {
        synchronized(monitor) {
            check(!closed) { "Render coordinator is closed." }

            val currentRevision = latestRevision
            if (currentRevision != null &&
                request.documentRevision.value < currentRevision.value
            ) {
                return latestRequestId
            }

            latestRevision = request.documentRevision
            val requestId = ++latestRequestId

            pendingJob?.cancel()
            engine.cancelObsoleteBefore(request.documentRevision)
            mutableState.value = RenderState.Scheduled(request.documentRevision, requestId)

            pendingJob = scope.launch {
                if (debounceMillis > 0L) delay(debounceMillis)
                if (!isCurrent(requestId)) return@launch

                mutableState.value = RenderState.Rendering(request.documentRevision, requestId)
                try {
                    val frame = renderMutex.withLock {
                        if (!isCurrent(requestId)) {
                            null
                        } else {
                            withContext(renderDispatcher) {
                                engine.render(request)
                            }
                        }
                    } ?: return@launch

                    if (frame.documentRevision != request.documentRevision) {
                        error(
                            "Layoutlib returned revision ${frame.documentRevision.value} " +
                                "for request ${request.documentRevision.value}."
                        )
                    }
                    if (isCurrent(requestId)) {
                        mutableState.value = RenderState.Ready(frame, requestId)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Throwable) {
                    if (isCurrent(requestId)) {
                        mutableState.value = RenderState.Failed(
                            request.documentRevision,
                            requestId,
                            failure
                        )
                    }
                }
            }
            return requestId
        }
    }

    private fun isCurrent(requestId: Long): Boolean =
        synchronized(monitor) {
            !closed && requestId == latestRequestId
        }

    override fun close() {
        synchronized(monitor) {
            if (closed) return
            closed = true
            pendingJob?.cancel()
            pendingJob = null
            mutableState.value = RenderState.Idle
        }
        engine.close()
        scope.cancel()
    }
}
