package com.zerostudio.designer.ui.editor.scene

import com.zerostudio.designer.ui.editor.model.LayoutDocument
import com.zerostudio.designer.ui.editor.model.LayoutNode

/**
 * Geometry-only snapshot for the interaction surface.
 *
 * Coordinates are normalized to the preview content bounds (0f..1f). The
 * document model intentionally has no pixel geometry; a real Layoutlib
 * adapter will replace these demo bounds with ViewInfo-derived rectangles.
 */
data class SceneBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    init {
        require(left <= right && top <= bottom)
    }

    fun contains(x: Float, y: Float): Boolean =
        x in left..right && y in top..bottom
}

data class SceneNode(
    val nodeId: String,
    val bounds: SceneBounds,
    val zIndex: Int = 0
)

data class SceneSnapshot(
    val documentRevision: Long,
    val nodes: List<SceneNode>,
    val isDemo: Boolean = true
) {
    fun hitTest(x: Float, y: Float): String? =
        nodes.asSequence()
            .filter { it.bounds.contains(x, y) }
            .maxByOrNull { it.zIndex }
            ?.nodeId
}

/** Stable placeholder geometry used only by the static Demo preview. */
fun LayoutDocument.toDemoSceneSnapshot(revision: Long = 0L): SceneSnapshot {
    val nodes = buildList {
        add(SceneNode(root.id, SceneBounds(.04f, .04f, .96f, .96f), zIndex = 0))
        fun visit(node: LayoutNode, index: Int) {
            val bounds = when (node.id) {
                "title" -> SceneBounds(.08f, .13f, .92f, .28f)
                "hero_image" -> SceneBounds(.08f, .34f, .92f, .76f)
                "continue" -> SceneBounds(.52f, .80f, .92f, .91f)
                else -> null
            }
            if (bounds != null) add(SceneNode(node.id, bounds, zIndex = index + 1))
            node.children.forEachIndexed { childIndex, child -> visit(child, childIndex) }
        }
        root.children.forEachIndexed { childIndex, child -> visit(child, childIndex) }
    }
    return SceneSnapshot(revision, nodes)
}
