package com.zerostudio.idea.designer.designer.interaction

import com.zerostudio.idea.designer.core.geometry.PointD
import com.zerostudio.idea.designer.core.geometry.ViewportTransform
import com.zerostudio.idea.designer.designer.scene.DesignerScene
import com.zerostudio.idea.designer.designer.scene.SceneComponent
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

sealed interface InteractionAction {
    data class SelectionChanged(val componentIds: Set<String>) : InteractionAction
    data class MarqueeSelectionChanged(val componentIds: Set<String>) : InteractionAction
    data class ComponentDrag(val componentId: String, val totalDelta: PointD) : InteractionAction
    data class ComponentDragFinished(val componentId: String, val totalDelta: PointD) : InteractionAction
    data class ViewportChanged(val transform: ViewportTransform) : InteractionAction
    data object GestureCancelled : InteractionAction
}

/**
 * Converts raw surface inputs into semantic selection, drag, pan and zoom actions.
 *
 * The handler does not mutate XML. ComponentDrag actions are consumed by a ViewHandler or
 * document transaction layer, keeping pointer mechanics separate from source edits.
 */
class InteractionHandler(
    initialScene: DesignerScene,
    initialViewport: ViewportTransform = ViewportTransform(),
    private val dragThresholdPx: Double = 4.0,
    private val minScale: Double = 0.1,
    private val maxScale: Double = 8.0
) {
    private sealed interface Gesture {
        val pointerId: Int

        data class Component(
            override val pointerId: Int,
            val componentId: String,
            val startContent: PointD,
            val startScreen: PointD,
            val previousSelection: Set<String>,
            val previousHover: String?,
            var dragging: Boolean = false
        ) : Gesture

        data class Marquee(
            override val pointerId: Int,
            val startContent: PointD,
            val previousSelection: Set<String>,
            val previousHover: String?
        ) : Gesture
    }

    var scene: DesignerScene = initialScene
        private set

    var viewport: ViewportTransform = initialViewport
        private set

    private var gesture: Gesture? = null

    init {
        require(dragThresholdPx >= 0.0 && dragThresholdPx.isFinite())
        require(minScale > 0.0 && minScale.isFinite())
        require(maxScale >= minScale && maxScale.isFinite())
    }

    fun dispatch(input: SurfaceInput): List<InteractionAction> = when (input) {
        is SurfaceInput.Down -> onDown(input)
        is SurfaceInput.Move -> onMove(input)
        is SurfaceInput.Up -> onUp(input)
        is SurfaceInput.Cancel -> onCancel(input)
        is SurfaceInput.Scroll -> onScroll(input)
        is SurfaceInput.Zoom -> onZoom(input)
    }

    /** Replaces the scene after a render and drops gesture state tied to the old geometry. */
    fun updateScene(next: DesignerScene) {
        val validIds = collectIds(next.components)
        scene = next.copy(
            selection = next.selection.intersect(validIds),
            hover = next.hover?.takeIf { it in validIds }
        )
        gesture = null
    }

    private fun onDown(input: SurfaceInput.Down): List<InteractionAction> {
        if (gesture != null || !input.position.isFinite()) return emptyList()
        val contentPoint = viewport.screenToContent(input.position)
        if (!contentPoint.isFinite()) return emptyList()
        val hit = hitTest(scene.components, contentPoint)
        if (hit != null) {
            val previousSelection = scene.selection
            val previousHover = scene.hover
            scene = scene.copy(selection = setOf(hit.stableId), hover = hit.stableId)
            gesture = Gesture.Component(
                pointerId = input.pointerId,
                componentId = hit.stableId,
                startContent = contentPoint,
                startScreen = input.position,
                previousSelection = previousSelection,
                previousHover = previousHover
            )
            return listOf(InteractionAction.SelectionChanged(scene.selection))
        }

        gesture = Gesture.Marquee(
            pointerId = input.pointerId,
            startContent = contentPoint,
            previousSelection = scene.selection,
            previousHover = scene.hover
        )
        return emptyList()
    }

    private fun onMove(input: SurfaceInput.Move): List<InteractionAction> {
        if (!input.position.isFinite()) return emptyList()
        val active = gesture ?: return emptyList()
        if (active.pointerId != input.pointerId) return emptyList()
        val contentPoint = viewport.screenToContent(input.position)
        if (!contentPoint.isFinite()) return emptyList()

        return when (active) {
            is Gesture.Component -> {
                val totalDelta = subtract(contentPoint, active.startContent)
                if (!totalDelta.isFinite()) return emptyList()
                val screenDistance = hypot(
                    input.position.x - active.startScreen.x,
                    input.position.y - active.startScreen.y
                )
                if (screenDistance < dragThresholdPx) return emptyList()
                active.dragging = true
                listOf(InteractionAction.ComponentDrag(active.componentId, totalDelta))
            }
            is Gesture.Marquee -> {
                val selection = selectIntersecting(
                    scene.components,
                    active.startContent,
                    contentPoint
                )
                scene = scene.copy(selection = selection)
                listOf(InteractionAction.MarqueeSelectionChanged(selection))
            }
        }
    }

    private fun onUp(input: SurfaceInput.Up): List<InteractionAction> {
        val active = gesture ?: return emptyList()
        if (active.pointerId != input.pointerId) return emptyList()
        if (!input.position.isFinite()) {
            return onCancel(SurfaceInput.Cancel(input.position, input.pointerId))
        }
        val contentPoint = viewport.screenToContent(input.position)
        if (!contentPoint.isFinite()) {
            return onCancel(SurfaceInput.Cancel(input.position, input.pointerId))
        }
        gesture = null

        return when (active) {
            is Gesture.Component -> {
                if (!active.dragging) {
                    emptyList()
                } else {
                    listOf(
                        InteractionAction.ComponentDragFinished(
                            active.componentId,
                            subtract(contentPoint, active.startContent).takeIf { it.isFinite() }
                                ?: return emptyList()
                        )
                    )
                }
            }
            is Gesture.Marquee -> {
                val selection = selectIntersecting(
                    scene.components,
                    active.startContent,
                    contentPoint
                )
                scene = scene.copy(selection = selection, hover = null)
                listOf(InteractionAction.SelectionChanged(selection))
            }
        }
    }

    private fun onCancel(input: SurfaceInput.Cancel): List<InteractionAction> {
        val active = gesture ?: return emptyList()
        if (active.pointerId != input.pointerId) return emptyList()
        gesture = null
        scene = when (active) {
            is Gesture.Component -> scene.copy(
                selection = active.previousSelection,
                hover = active.previousHover
            )
            is Gesture.Marquee -> scene.copy(
                selection = active.previousSelection,
                hover = active.previousHover
            )
        }
        return listOf(InteractionAction.GestureCancelled)
    }

    private fun onScroll(input: SurfaceInput.Scroll): List<InteractionAction> {
        if (gesture != null || !input.position.isFinite() ||
            !input.deltaX.isFinite() || !input.deltaY.isFinite()
        ) return emptyList()
        val nextX = viewport.translateX - input.deltaX
        val nextY = viewport.translateY - input.deltaY
        if (!nextX.isFinite() || !nextY.isFinite()) return emptyList()
        viewport = ViewportTransform(viewport.scale, nextX, nextY)
        return listOf(InteractionAction.ViewportChanged(viewport))
    }

    private fun onZoom(input: SurfaceInput.Zoom): List<InteractionAction> {
        if (gesture != null || !input.position.isFinite() ||
            !input.factor.isFinite() || input.factor <= 0.0
        ) return emptyList()
        viewport = try {
            viewport.zoomAt(input.position, input.factor, minScale, maxScale)
        } catch (_: IllegalArgumentException) {
            return emptyList()
        }
        return listOf(InteractionAction.ViewportChanged(viewport))
    }

    private fun hitTest(
        components: List<SceneComponent>,
        point: PointD
    ): SceneComponent? {
        for (component in components.asReversed()) {
            hitTest(component.children, point)?.let { return it }
            if (contains(component, point)) return component
        }
        return null
    }

    private fun selectIntersecting(
        components: List<SceneComponent>,
        start: PointD,
        end: PointD
    ): Set<String> {
        val selection = linkedSetOf<String>()
        val left = min(start.x, end.x)
        val top = min(start.y, end.y)
        val right = max(start.x, end.x)
        val bottom = max(start.y, end.y)

        fun collect(nodes: List<SceneComponent>) {
            nodes.forEach { component ->
                val bounds = component.bounds
                if (bounds.right >= left && bounds.left <= right &&
                    bounds.bottom >= top && bounds.top <= bottom
                ) {
                    selection += component.stableId
                }
                collect(component.children)
            }
        }
        collect(components)
        return selection
    }

    private fun contains(component: SceneComponent, point: PointD): Boolean {
        val bounds = component.bounds
        return point.x >= bounds.left && point.x <= bounds.right &&
            point.y >= bounds.top && point.y <= bounds.bottom
    }

    private fun collectIds(components: List<SceneComponent>): Set<String> = buildSet {
        fun collect(nodes: List<SceneComponent>) {
            nodes.forEach { component ->
                add(component.stableId)
                collect(component.children)
            }
        }
        collect(components)
    }

    private fun PointD.isFinite(): Boolean = x.isFinite() && y.isFinite()

    private fun subtract(first: PointD, second: PointD) =
        PointD(first.x - second.x, first.y - second.y)
}
