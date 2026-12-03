package com.zerostudio.designer.ui.editor.scene

import com.zerostudio.designer.ui.editor.model.demoLayoutDocument
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SceneSnapshotTest {
    @Test
    fun hitTestReturnsTopmostDemoNode() {
        val scene = demoLayoutDocument().toDemoSceneSnapshot(revision = 7)

        assertEquals("title", scene.hitTest(.5f, .2f))
        assertEquals("hero_image", scene.hitTest(.5f, .5f))
        assertEquals("continue", scene.hitTest(.7f, .85f))
        assertNull(scene.hitTest(.01f, .01f))
        assertEquals(7L, scene.documentRevision)
    }
}
