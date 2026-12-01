package com.zerostudio.idea.designer.core.geometry

import kotlin.math.max
import kotlin.math.min

data class PointD(val x: Double, val y: Double)

data class ViewportTransform(
    val scale: Double = 1.0,
    val translateX: Double = 0.0,
    val translateY: Double = 0.0
) {
    init {
        require(scale.isFinite() && scale > 0.0)
        require(translateX.isFinite() && translateY.isFinite())
    }

    fun contentToScreen(point: PointD): PointD =
        PointD(point.x * scale + translateX, point.y * scale + translateY)

    fun screenToContent(point: PointD): PointD =
        PointD((point.x - translateX) / scale, (point.y - translateY) / scale)

    fun panBy(dx: Double, dy: Double): ViewportTransform =
        copy(translateX = translateX + dx, translateY = translateY + dy)

    fun zoomAt(
        screenAnchor: PointD,
        factor: Double,
        minScale: Double = 0.1,
        maxScale: Double = 8.0
    ): ViewportTransform {
        require(factor.isFinite() && factor > 0.0)
        require(minScale > 0.0 && maxScale >= minScale)
        val contentAnchor = screenToContent(screenAnchor)
        val newScale = min(max(scale * factor, minScale), maxScale)
        return ViewportTransform(
            scale = newScale,
            translateX = screenAnchor.x - contentAnchor.x * newScale,
            translateY = screenAnchor.y - contentAnchor.y * newScale
        )
    }
}
