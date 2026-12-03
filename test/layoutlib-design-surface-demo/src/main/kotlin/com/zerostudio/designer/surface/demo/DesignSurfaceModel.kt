package com.zerostudio.designer.surface.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.abs
import kotlin.math.min

/**
 * Optional device shell. Frame images use frame-pixel coordinates; screenBounds
 * identifies where the renderer image is composited. The back layer is drawn
 * before screen pixels and the front layer after them.
 */
data class DesignSurfaceDeviceFrame(
    val widthPx: Int,
    val heightPx: Int,
    val screenBounds: Rect,
    val backImage: ImageBitmap? = null,
    val frontImage: ImageBitmap? = null,
) {
    init {
        require(widthPx > 0 && heightPx > 0)
        require(screenBounds.left >= 0f && screenBounds.top >= 0f &&
            screenBounds.right <= widthPx && screenBounds.bottom <= heightPx)
        require(screenBounds.width > 0f && screenBounds.height > 0f)
    }
}

/**
 * Immutable renderer output consumed by the design surface.
 *
 * Bounds are expressed in the snapshot's pixel coordinate space. [image] is
 * optional: when supplied it is drawn as the rendered frame; without it the
 * surface draws selectable geometry placeholders.
 */
data class DesignSurfaceSnapshot(
    val widthPx: Int,
    val heightPx: Int,
    val nodes: List<DesignSurfaceNode>,
    val image: ImageBitmap? = null,
    val deviceFrame: DesignSurfaceDeviceFrame? = null,
) {
    init {
        require(widthPx > 0) { "widthPx must be positive" }
        require(heightPx > 0) { "heightPx must be positive" }
        deviceFrame?.let {
            require(abs(it.screenBounds.width - widthPx) < 0.5f &&
                abs(it.screenBounds.height - heightPx) < 0.5f) {
                "Device frame screen size must match snapshot dimensions"
            }
        }
        require(nodes.map { it.id }.toSet().size == nodes.size) {
            "Node ids must be unique within a snapshot"
        }
    }

    val canvasWidthPx: Int get() = deviceFrame?.widthPx ?: widthPx
    val canvasHeightPx: Int get() = deviceFrame?.heightPx ?: heightPx
    val screenOrigin: Offset get() = deviceFrame?.screenBounds?.topLeft ?: Offset.Zero

    fun nodeById(id: String): DesignSurfaceNode? = nodes.firstOrNull { it.id == id }

    /** Returns the visually topmost node containing [point]. */
    fun hitTest(point: Offset): DesignSurfaceNode? =
        nodes.withIndex()
            .filter { it.value.bounds.contains(point) }
            .maxWithOrNull(compareBy<IndexedValue<DesignSurfaceNode>> { it.value.zIndex }.thenBy { it.index })
            ?.value
}

/** One selectable element in renderer pixel coordinates. */
data class DesignSurfaceNode(
    val id: String,
    val name: String,
    val bounds: Rect,
    val zIndex: Int = 0,
    val parentId: String? = null,
    val properties: Map<String, String> = emptyMap(),
) {
    init {
        require(id.isNotBlank()) { "Node id must not be blank" }
        require(name.isNotBlank()) { "Node name must not be blank" }
        require(bounds.left.isFinite() && bounds.top.isFinite() &&
            bounds.right.isFinite() && bounds.bottom.isFinite()
        ) { "Node bounds must be finite" }
        require(bounds.width >= 0f && bounds.height >= 0f) { "Node bounds must not be inverted" }
    }
}

/** Converts between surface-local coordinates and renderer pixel coordinates. */
data class DesignSurfaceTransform(
    val scale: Float,
    val translation: Offset,
) {
    init {
        require(scale > 0f && scale.isFinite()) { "scale must be finite and positive" }
    }

    fun toScene(point: Offset): Offset =
        Offset((point.x - translation.x) / scale, (point.y - translation.y) / scale)

    fun toSurface(point: Offset): Offset =
        Offset(point.x * scale + translation.x, point.y * scale + translation.y)

    companion object {
        fun fit(
            sceneWidth: Int,
            sceneHeight: Int,
            viewport: Size,
            zoom: Float = 1f,
            pan: Offset = Offset.Zero,
        ): DesignSurfaceTransform {
            require(sceneWidth > 0 && sceneHeight > 0)
            require(viewport.width > 0f && viewport.height > 0f) { "viewport dimensions must be positive" }
            require(zoom > 0f && zoom.isFinite())
            val fitScale = min(viewport.width / sceneWidth, viewport.height / sceneHeight)
            val scale = fitScale * zoom
            return DesignSurfaceTransform(
                scale = scale,
                translation = Offset(
                    (viewport.width - sceneWidth * scale) / 2f + pan.x,
                    (viewport.height - sceneHeight * scale) / 2f + pan.y,
                ),
            )
        }
    }
}

internal fun createDemoScene(): DesignSurfaceSnapshot = DesignSurfaceSnapshot(
    widthPx = 360,
    heightPx = 680,
    deviceFrame = DesignSurfaceDeviceFrame(
        widthPx = 420,
        heightPx = 820,
        screenBounds = Rect(30f, 70f, 390f, 750f),
    ),
    nodes = listOf(
        DesignSurfaceNode("root", "Column", Rect(24f, 24f, 336f, 656f), zIndex = 0),
        DesignSurfaceNode("header", "TopAppBar", Rect(24f, 24f, 336f, 104f), zIndex = 1, parentId = "root"),
        DesignSurfaceNode("title", "Text · Welcome", Rect(44f, 48f, 240f, 84f), zIndex = 2, parentId = "header"),
        DesignSurfaceNode("hero", "Card", Rect(44f, 128f, 316f, 332f), zIndex = 1, parentId = "root"),
        DesignSurfaceNode("hero-title", "Text · Preview", Rect(64f, 156f, 284f, 202f), zIndex = 2, parentId = "hero"),
        DesignSurfaceNode("hero-body", "Text · Description", Rect(64f, 220f, 284f, 280f), zIndex = 2, parentId = "hero"),
        DesignSurfaceNode("action", "Button", Rect(64f, 292f, 284f, 320f), zIndex = 2, parentId = "hero"),
        DesignSurfaceNode("footer", "NavigationBar", Rect(24f, 584f, 336f, 656f), zIndex = 1, parentId = "root"),
    ),
)
