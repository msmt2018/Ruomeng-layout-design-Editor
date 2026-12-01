package com.zerostudio.idea.designer.designer.interaction

import com.zerostudio.idea.designer.core.geometry.PointD

sealed interface SurfaceInput {
    val position: PointD

    data class Down(override val position: PointD, val pointerId: Int) : SurfaceInput
    data class Move(override val position: PointD, val pointerId: Int) : SurfaceInput
    data class Up(override val position: PointD, val pointerId: Int) : SurfaceInput
    data class Cancel(override val position: PointD, val pointerId: Int) : SurfaceInput
    data class Scroll(
        override val position: PointD,
        val deltaX: Double,
        val deltaY: Double
    ) : SurfaceInput
    data class Zoom(override val position: PointD, val factor: Double) : SurfaceInput
}
