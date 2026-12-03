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
