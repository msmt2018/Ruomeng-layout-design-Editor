package com.zerostudio.designer.surface.demo

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DesignSurfaceSceneTest {
    private val scene = createDemoScene()

    @Test
    fun hitTestReturnsTopmostMatchingNode() {
        assertEquals("hero-title", scene.hitTest(Offset(100f, 170f))?.id)
        assertEquals("action", scene.hitTest(Offset(100f, 300f))?.id)
    }

    @Test
    fun hitTestReturnsNullOutsideSceneNodes() {
        assertNull(scene.hitTest(Offset(350f, 660f)))
    }

    @Test
    fun nodeLookupUsesStableId() {
        assertEquals("Card", scene.nodeById("hero")?.label)
        assertNull(scene.nodeById("not-present"))
    }
}
