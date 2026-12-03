package com.zerostudio.designer.surface.demo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSurfaceModelTest {
    private val snapshot = createDemoScene()

    @Test
    fun hitTestReturnsHighestZIndexThenLatestNode() {
        assertEquals("hero-title", snapshot.hitTest(Offset(100f, 170f))?.id)
        assertEquals("action", snapshot.hitTest(Offset(100f, 300f))?.id)
    }

    @Test
    fun hitTestReturnsNullOutsideAllNodes() {
        assertNull(snapshot.hitTest(Offset(350f, 660f)))
    }

    @Test
    fun nodeLookupUsesStableId() {
        assertEquals("Card", snapshot.nodeById("hero")?.name)
        assertNull(snapshot.nodeById("not-present"))
    }

    @Test
    fun transformMapsScenePointToSurfaceAndBack() {
        val transform = DesignSurfaceTransform.fit(
            sceneWidth = 360,
            sceneHeight = 680,
            viewport = Size(420f, 760f),
            zoom = 1.4f,
            pan = Offset(13f, -7f),
        )
        val source = Offset(124f, 238f)
        val restored = transform.toScene(transform.toSurface(source))
        assertTrue(kotlin.math.abs(source.x - restored.x) < 0.001f)
        assertTrue(kotlin.math.abs(source.y - restored.y) < 0.001f)
    }

    @Test
    fun deviceFrameMapsCanvasCoordinatesToScreenLocalNodes() {
        val frame = DesignSurfaceDeviceFrame(
            widthPx = 420,
            heightPx = 820,
            screenBounds = Rect(30f, 70f, 390f, 750f),
        )
        val framed = snapshot.copy(deviceFrame = frame)
        assertEquals(420, framed.canvasWidthPx)
        assertEquals(820, framed.canvasHeightPx)
        assertEquals(Offset(30f, 70f), framed.screenOrigin)
        assertEquals("hero", framed.hitTest(Offset(80f, 150f))?.id)
    }

    @Test
    fun deviceFrameRejectsScreenOutsideFrame() {
        try {
            DesignSurfaceDeviceFrame(300, 600, Rect(-1f, 10f, 299f, 590f))
            throw AssertionError("Expected invalid screen bounds to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }

    @Test
    fun marqueeSelectsIntersectingNodesInEitherDragDirection() {
        val state = DesignSurfaceInteractionState()
            .beginMarquee(Offset(330f, 340f))
            .updateMarquee(Offset(40f, 120f))
            .completeMarquee(snapshot)
        assertTrue(state.selectedNodeIds.contains("hero"))
        assertTrue(state.selectedNodeIds.contains("hero-title"))
        assertNull(state.marqueeBounds)
    }

    @Test
    fun additiveSelectionTogglesNodesWithoutDroppingOtherSelection() {
        val first = DesignSurfaceInteractionState().select("hero")
        val second = first.select("action", additive = true)
        val third = second.select("hero", additive = true)
        assertEquals(setOf("hero", "action"), second.selectedNodeIds)
        assertEquals(setOf("action"), third.selectedNodeIds)
    }

    @Test
    fun hoverAndClearSelectionAreIndependent() {
        val state = DesignSurfaceInteractionState()
            .select("hero")
            .hover("action")
            .clearSelection()
        assertTrue(state.selectedNodeIds.isEmpty())
        assertEquals("action", state.hoveredNodeId)
    }

    @Test
    fun snapshotRejectsDuplicateNodeIds() {
        val duplicate = DesignSurfaceNode("same", "Box", Rect(0f, 0f, 10f, 10f))
        try {
            DesignSurfaceSnapshot(100, 100, listOf(duplicate, duplicate))
            throw AssertionError("Expected duplicate ids to be rejected")
        } catch (_: IllegalArgumentException) {
            // Expected.
        }
    }
}
