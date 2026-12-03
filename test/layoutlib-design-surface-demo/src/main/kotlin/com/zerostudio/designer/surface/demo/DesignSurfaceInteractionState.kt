package com.zerostudio.designer.surface.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.max
import kotlin.math.min

/**
 * Immutable interaction state for the Scene layer.
 *
 * Coordinates in [marqueeBounds] are screen-local renderer pixels, matching
 * [DesignSurfaceNode.bounds]. The state is independent of Compose pointer
 * events so it can be driven by mouse, touch, stylus, or tests.
 */
data class DesignSurfaceInteractionState(
    val selectedNodeIds: Set<String> = emptySet(),
    val hoveredNodeId: String? = null,
    val marqueeBounds: Rect? = null,
    val marqueeOrigin: Offset? = null,
) {
    fun select(nodeId: String?, additive: Boolean = false): DesignSurfaceInteractionState {
        if (nodeId == null) {
            return if (additive) this else copy(selectedNodeIds = emptySet())
        }
        val next = if (!additive) {
            setOf(nodeId)
        } else if (nodeId in selectedNodeIds) {
            selectedNodeIds - nodeId
        } else {
            selectedNodeIds + nodeId
        }
        return copy(selectedNodeIds = next, marqueeBounds = null, marqueeOrigin = null)
    }

    fun hover(nodeId: String?): DesignSurfaceInteractionState =
        if (hoveredNodeId == nodeId) this else copy(hoveredNodeId = nodeId)

    fun beginMarquee(origin: Offset): DesignSurfaceInteractionState =
        copy(marqueeBounds = Rect(origin, origin), marqueeOrigin = origin)

    fun updateMarquee(current: Offset): DesignSurfaceInteractionState {
        val start = marqueeOrigin ?: return this
        return copy(
            marqueeBounds = Rect(
                left = min(start.x, current.x),
                top = min(start.y, current.y),
                right = max(start.x, current.x),
                bottom = max(start.y, current.y),
            ),
        )
    }

    /** Selects every node intersecting the current marquee rectangle. */
    fun completeMarquee(
        snapshot: DesignSurfaceSnapshot,
        additive: Boolean = false,
    ): DesignSurfaceInteractionState {
        val area = marqueeBounds ?: return this
        val matches = snapshot.nodes.asSequence()
            .filter { node ->
                node.bounds.left <= area.right &&
                    node.bounds.right >= area.left &&
                    node.bounds.top <= area.bottom &&
                    node.bounds.bottom >= area.top
            }
            .map { it.id }
            .toSet()
        return copy(
            selectedNodeIds = if (additive) selectedNodeIds + matches else matches,
            marqueeBounds = null,
            marqueeOrigin = null,
        )
    }

    fun clearSelection(): DesignSurfaceInteractionState =
        copy(selectedNodeIds = emptySet(), marqueeBounds = null, marqueeOrigin = null)
}
