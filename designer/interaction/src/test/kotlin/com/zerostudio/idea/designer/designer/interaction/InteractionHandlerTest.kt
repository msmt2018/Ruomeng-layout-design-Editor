package com.zerostudio.idea.designer.designer.interaction

import com.zerostudio.idea.designer.core.geometry.PointD
import com.zerostudio.idea.designer.core.geometry.ViewportTransform
import com.zerostudio.idea.designer.designer.scene.DesignerScene
import com.zerostudio.idea.designer.designer.scene.SceneComponent
import com.zerostudio.idea.designer.layoutlib.api.RenderedBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InteractionHandlerTest {
    private fun component(
        id: String,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        children: List<SceneComponent> = emptyList()
    ) = SceneComponent(
        stableId = id,
        qualifiedClassName = id,
        bounds = RenderedBounds(left, top, right, bottom),
        children = children
    )

    private fun scene() = DesignerScene(
        documentRevision = 1,
        components = listOf(
            component(
                "root", 0f, 0f, 100f, 100f,
                listOf(
                    component("first", 10f, 10f, 40f, 40f),
                    component("second", 20f, 20f, 60f, 60f)
                )
            )
        )
    )

    @Test
    fun selectsTopmostHitComponentAndIgnoresMismatchedPointerIds() {
        val handler = InteractionHandler(scene())
        val actions = handler.dispatch(SurfaceInput.Down(PointD(25.0, 25.0), pointerId = 1))

        assertEquals(setOf("second"), handler.scene.selection)
        assertEquals(listOf(InteractionAction.SelectionChanged(setOf("second"))), actions)
        assertTrue(handler.dispatch(SurfaceInput.Move(PointD(30.0, 30.0), pointerId = 2)).isEmpty())
    }

    @Test
    fun convertsScreenDragDeltaIntoContentCoordinatesAndFinishesGesture() {
        val handler = InteractionHandler(
            scene(),
            initialViewport = ViewportTransform(scale = 2.0)
        )
        handler.dispatch(SurfaceInput.Down(PointD(50.0, 50.0), pointerId = 7))

        val move = handler.dispatch(SurfaceInput.Move(PointD(70.0, 60.0), pointerId = 7))
        assertEquals(
            listOf(InteractionAction.ComponentDrag("second", PointD(10.0, 5.0))),
            move
        )

        val up = handler.dispatch(SurfaceInput.Up(PointD(80.0, 70.0), pointerId = 7))
        assertEquals(
            listOf(InteractionAction.ComponentDragFinished("second", PointD(15.0, 10.0))),
            up
        )
    }

    @Test
    fun marqueeSelectsAllIntersectingComponentsAndCommitsOnUp() {
        val handler = InteractionHandler(scene())
        handler.dispatch(SurfaceInput.Down(PointD(120.0, 120.0), pointerId = 1))
        val move = handler.dispatch(SurfaceInput.Move(PointD(15.0, 15.0), pointerId = 1))

        assertTrue(move.single() is InteractionAction.MarqueeSelectionChanged)
        assertEquals(setOf("root", "first", "second"), handler.scene.selection)
        val up = handler.dispatch(SurfaceInput.Up(PointD(15.0, 15.0), pointerId = 1))
        assertEquals(listOf(InteractionAction.SelectionChanged(setOf("root", "first", "second"))), up)
    }

    @Test
    fun scrollPansAndZoomKeepsTheContentPointUnderTheAnchor() {
        val handler = InteractionHandler(scene())
        val pan = handler.dispatch(
            SurfaceInput.Scroll(PointD(0.0, 0.0), deltaX = 5.0, deltaY = -3.0)
        )
        assertEquals(
            listOf(InteractionAction.ViewportChanged(ViewportTransform(1.0, -5.0, 3.0))),
            pan
        )

        val anchor = PointD(30.0, 40.0)
        val contentBefore = handler.viewport.screenToContent(anchor)
        handler.dispatch(SurfaceInput.Zoom(anchor, factor = 2.0))
        val contentAfter = handler.viewport.screenToContent(anchor)
        assertEquals(contentBefore, contentAfter)
        assertEquals(2.0, handler.viewport.scale, 0.0)
    }

    @Test
    fun cancelRestoresPreviousSelectionAndHover() {
        val initial = scene().copy(selection = setOf("first"), hover = "first")
        val handler = InteractionHandler(initial)
        handler.dispatch(SurfaceInput.Down(PointD(25.0, 25.0), pointerId = 3))
        val actions = handler.dispatch(SurfaceInput.Cancel(PointD(25.0, 25.0), pointerId = 3))

        assertEquals(setOf("first"), handler.scene.selection)
        assertEquals("first", handler.scene.hover)
        assertEquals(listOf(InteractionAction.GestureCancelled), actions)
    }

    @Test
    fun updateSceneDropsSelectionForRemovedComponents() {
        val handler = InteractionHandler(scene().copy(selection = setOf("first", "removed")))
        handler.updateScene(scene().copy(components = listOf(component("root", 0f, 0f, 100f, 100f))))

        assertEquals(emptySet<String>(), handler.scene.selection)
    }

    @Test
    fun ignoresAdditionalPointerDownAndNonFiniteInputs() {
        val handler = InteractionHandler(scene())
        handler.dispatch(SurfaceInput.Down(PointD(25.0, 25.0), pointerId = 1))

        assertTrue(handler.dispatch(SurfaceInput.Down(PointD(50.0, 50.0), pointerId = 2)).isEmpty())
        assertTrue(handler.dispatch(SurfaceInput.Move(PointD(Double.NaN, 0.0), pointerId = 1)).isEmpty())
        assertTrue(handler.dispatch(SurfaceInput.Zoom(PointD(0.0, 0.0), factor = -1.0)).isEmpty())
        assertEquals(setOf("second"), handler.scene.selection)
    }


}
