package com.zerostudio.idea.designer.designer.scene

import com.zerostudio.idea.designer.core.common.DocumentRevision
import com.zerostudio.idea.designer.core.xml.document.XmlDocumentSnapshot
import com.zerostudio.idea.designer.core.xml.model.XmlModelBuilder
import com.zerostudio.idea.designer.core.xml.parser.TolerantXmlParser
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.layoutlib.api.RenderedBounds
import com.zerostudio.idea.designer.layoutlib.api.RenderedViewInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutlibSceneManagerTest {
    private val parser = TolerantXmlParser()
    private val manager = LayoutlibSceneManager()

    private fun model(revision: Int, source: String): com.zerostudio.idea.designer.core.xml.model.XmlModelTree {
        val snapshot = XmlDocumentSnapshot(DocumentRevision(revision), source)
        return XmlModelBuilder.build(snapshot, parser.parse(snapshot))
    }

    private fun frame(
        revision: Int,
        vararg views: RenderedViewInfo
    ) = RenderFrame(
        documentRevision = DocumentRevision(revision),
        widthPx = 100,
        heightPx = 100,
        pixels = IntArray(10_000),
        viewInfo = views.toList(),
        renderDurationNanos = 1L
    )

    private fun bounds(left: Float, top: Float, right: Float, bottom: Float) =
        RenderedBounds(left, top, right, bottom)

    @Test
    fun mapsRenderedHierarchyToModelStableIdsAndPixelBounds() {
        val model = model(4, "<LinearLayout><TextView/><Button/></LinearLayout>")
        val root = model.roots.single()
        val text = root.elementChildren[0]
        val button = root.elementChildren[1]
        val rendered = frame(
            4,
            RenderedViewInfo(
                stableId = null,
                qualifiedClassName = "android.widget.LinearLayout",
                bounds = bounds(0f, 0f, 100f, 100f),
                children = listOf(
                    RenderedViewInfo(null, "android.widget.TextView", bounds(0f, 0f, 50f, 20f)),
                    RenderedViewInfo(null, "android.widget.Button", bounds(0f, 30f, 60f, 60f))
                )
            )
        )

        val scene = manager.synchronize(model, rendered)
        val sceneRoot = scene.components.single()

        assertEquals(root.stableId, sceneRoot.stableId)
        assertEquals(text.stableId, sceneRoot.children[0].stableId)
        assertEquals(button.stableId, sceneRoot.children[1].stableId)
        assertEquals(bounds(0f, 0f, 50f, 20f), sceneRoot.children[0].bounds)
        assertEquals(4L, scene.documentRevision)
    }

    @Test
    fun preservesOnlySelectionAndHoverThatStillExistInTheNewScene() {
        val model = model(2, "<root><TextView/><Button/></root>")
        val root = model.roots.single()
        val textId = root.elementChildren[0].stableId
        val buttonId = root.elementChildren[1].stableId
        val previous = DesignerScene(
            documentRevision = 1,
            components = emptyList(),
            selection = setOf(textId, "removed-node"),
            hover = buttonId
        )
        val rendered = frame(
            2,
            RenderedViewInfo(
                root.stableId,
                "root",
                bounds(0f, 0f, 100f, 100f),
                children = listOf(
                    RenderedViewInfo(textId, "TextView", bounds(0f, 0f, 20f, 20f)),
                    RenderedViewInfo(buttonId, "Button", bounds(20f, 0f, 40f, 20f))
                )
            )
        )

        val scene = manager.synchronize(model, rendered, previous)

        assertEquals(setOf(textId), scene.selection)
        assertEquals(buttonId, scene.hover)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRenderFramesFromAnOlderDocumentRevision() {
        manager.synchronize(
            model(5, "<root/>"),
            frame(4, RenderedViewInfo(null, "root", bounds(0f, 0f, 1f, 1f)))
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteOrInvertedRenderedBounds() {
        manager.synchronize(
            model(1, "<root/>"),
            frame(1, RenderedViewInfo(null, "root", bounds(0f, 0f, Float.NaN, 1f)))
        )
    }

    @Test
    fun unmatchedRuntimeNodesStillReceiveDeterministicSceneIds() {
        val model = model(1, "<root/>")
        val rendered = frame(
            1,
            RenderedViewInfo(null, "runtime.generated.Decoration", bounds(1f, 2f, 3f, 4f))
        )

        val scene = manager.synchronize(model, rendered)

        assertTrue(scene.components.single().stableId.startsWith("render:root[0]"))
    }
}
