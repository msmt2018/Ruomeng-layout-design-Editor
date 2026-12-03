package com.zerostudio.designer.surface.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * Geometry-only scene representation. Source/model hierarchy is intentionally
 * not coupled to screen-space bounds.
 */
internal data class DemoSceneNode(
    val id: String,
    val label: String,
    val bounds: Rect,
)

internal data class DemoSceneSnapshot(
    val nodes: List<DemoSceneNode>,
) {
    fun hitTest(point: Offset): DemoSceneNode? =
        nodes.asReversed().firstOrNull { it.bounds.contains(point) }

    fun nodeById(id: String): DemoSceneNode? = nodes.firstOrNull { it.id == id }
}

internal fun createDemoScene(): DemoSceneSnapshot = DemoSceneSnapshot(
    nodes = listOf(
        DemoSceneNode("root", "Column", Rect(24f, 24f, 336f, 656f)),
        DemoSceneNode("header", "TopAppBar", Rect(24f, 24f, 336f, 104f)),
        DemoSceneNode("title", "Text · Welcome", Rect(44f, 48f, 240f, 84f)),
        DemoSceneNode("hero", "Card", Rect(44f, 128f, 316f, 332f)),
        DemoSceneNode("hero-title", "Text · Preview", Rect(64f, 156f, 284f, 202f)),
        DemoSceneNode("hero-body", "Text · Description", Rect(64f, 220f, 284f, 280f)),
        DemoSceneNode("action", "Button", Rect(64f, 292f, 284f, 320f)),
        DemoSceneNode("footer", "NavigationBar", Rect(24f, 584f, 336f, 656f)),
    ),
)
