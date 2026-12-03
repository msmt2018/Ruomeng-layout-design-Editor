package com.zerostudio.designer.surface.demo

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Creates a surface snapshot from a renderer-produced Android [Bitmap].
 *
 * [nodes] must use bitmap-local pixel coordinates. If [deviceFrame] is
 * supplied, its screen bounds must match the bitmap dimensions.
 */
fun designSurfaceSnapshotFromBitmap(
    bitmap: Bitmap,
    nodes: List<DesignSurfaceNode>,
    deviceFrame: DesignSurfaceDeviceFrame? = null,
): DesignSurfaceSnapshot {
    require(!bitmap.isRecycled) { "Renderer bitmap has already been recycled" }
    return DesignSurfaceSnapshot(
        widthPx = bitmap.width,
        heightPx = bitmap.height,
        nodes = nodes,
        image = bitmap.asImageBitmap(),
        deviceFrame = deviceFrame,
    )
}
