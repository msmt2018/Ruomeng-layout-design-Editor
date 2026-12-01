package com.zerostudio.idea.designer.layoutlib.api

import com.zerostudio.idea.designer.core.common.DocumentRevision

data class RenderRequest(
    val documentRevision: DocumentRevision,
    val xml: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val apiLevel: Int,
    val themeName: String? = null
) {
    init {
        require(widthPx > 0 && heightPx > 0)
        require(densityDpi > 0 && apiLevel > 0)
    }
}

data class RenderedBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class RenderedViewInfo(
    val stableId: String?,
    val qualifiedClassName: String,
    val bounds: RenderedBounds,
    val children: List<RenderedViewInfo> = emptyList()
)

class RenderFrame(
    val documentRevision: DocumentRevision,
    val widthPx: Int,
    val heightPx: Int,
    pixels: IntArray,
    val viewInfo: List<RenderedViewInfo>,
    val renderDurationNanos: Long
) {
    val pixels: IntArray = pixels.copyOf()

    init {
        require(widthPx > 0 && heightPx > 0)
        require(this.pixels.size == widthPx * heightPx)
        require(renderDurationNanos >= 0L)
    }
}

interface LayoutRenderEngine {
    suspend fun render(request: RenderRequest): RenderFrame
    fun cancelObsoleteBefore(revision: DocumentRevision)
    fun close()
}
