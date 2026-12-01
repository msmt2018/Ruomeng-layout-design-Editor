package com.zerostudio.idea.designer.core.geometry

import kotlin.test.Test
import kotlin.test.assertEquals

class ViewportTransformTest {
    @Test
    fun zoomKeepsTheScreenAnchorStable() {
        val transform = ViewportTransform(scale = 1.0, translateX = 30.0, translateY = 40.0)
        val anchor = PointD(150.0, 120.0)
        val zoomed = transform.zoomAt(anchor, factor = 2.0)
        assertEquals(anchor, zoomed.contentToScreen(transform.screenToContent(anchor)))
    }

    @Test
    fun coordinateConversionRoundTrips() {
        val transform = ViewportTransform(scale = 1.75, translateX = -12.0, translateY = 48.0)
        val point = PointD(320.0, 180.0)
        val result = transform.screenToContent(transform.contentToScreen(point))
        assertEquals(point.x, result.x, 1e-9)
        assertEquals(point.y, result.y, 1e-9)
    }
}
