package com.zerostudio.designer.surface.demo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Interactive Compose design surface.
 *
 * Supply a renderer-produced [DesignSurfaceSnapshot] to display a real frame.
 * If the snapshot has no image, the surface renders selectable geometry
 * placeholders so interaction can be developed independently of Layoutlib.
 */
@Composable
fun LayoutlibDesignSurfaceDemo(
    modifier: Modifier = Modifier,
    snapshot: DesignSurfaceSnapshot = remember { createDemoScene() },
    onSelectionChanged: (DesignSurfaceNode?) -> Unit = {},
) {
    var interactionState by remember(snapshot) {
        mutableStateOf(
            DesignSurfaceInteractionState(
                selectedNodeIds = setOfNotNull(
                    snapshot.nodes.firstOrNull { it.id == "hero" }?.id
                        ?: snapshot.nodes.firstOrNull()?.id,
                ),
            ),
        )
    }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val selectedNode = interactionState.selectedNodeIds.firstOrNull()?.let(snapshot::nodeById)
    val deviceFrame = snapshot.deviceFrame

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Design Surface", style = MaterialTheme.typography.titleLarge)
                Text(
                    when { deviceFrame != null -> "Device frame · ${snapshot.widthPx} × ${snapshot.heightPx}"; snapshot.image != null -> "Renderer frame"; else -> "Geometry preview · renderer image unavailable" },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { zoom = (zoom - 0.1f).coerceAtLeast(0.5f) }) { Text("−") }
                Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { zoom = (zoom + 0.1f).coerceAtMost(3f) }) { Text("+") }
                TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Fit") }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF20242A), RoundedCornerShape(20.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(snapshot, zoom, pan, onSelectionChanged) {
                        detectTapGestures { tap ->
                            val transform = DesignSurfaceTransform.fit(
                                snapshot.canvasWidthPx,
                                snapshot.canvasHeightPx,
                                Size(size.width.toFloat(), size.height.toFloat()),
                                zoom,
                                pan,
                            )
                            val canvasPoint = transform.toScene(tap)
                            val node = snapshot.hitTest(canvasPoint - snapshot.screenOrigin)
                            interactionState = interactionState.select(node?.id)
                            onSelectionChanged(node)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            pan += dragAmount
                        }
                    },
            ) {
                val transform = DesignSurfaceTransform.fit(
                    snapshot.canvasWidthPx,
                    snapshot.canvasHeightPx,
                    Size(size.width, size.height),
                    zoom,
                    pan,
                )
                translate(
                    left = transform.translation.x,
                    top = transform.translation.y,
                ) {
                    scale(scaleX = transform.scale, scaleY = transform.scale, pivot = Offset.Zero) {
                        drawRoundRect(
                            color = Color(0xFF090A0C),
                            topLeft = Offset(-16f, -16f),
                            size = Size(snapshot.canvasWidthPx + 32f, snapshot.canvasHeightPx + 32f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(32f),
                        )
                        deviceFrame?.backImage?.let { frame ->
                            drawImage(frame, dstOffset = IntOffset.Zero, dstSize = IntSize(snapshot.canvasWidthPx, snapshot.canvasHeightPx))
                        }
                        val screenLeft = deviceFrame?.screenBounds?.left ?: 0f
                        val screenTop = deviceFrame?.screenBounds?.top ?: 0f
                        clipRect(
                            left = screenLeft,
                            top = screenTop,
                            right = deviceFrame?.screenBounds?.right ?: snapshot.widthPx.toFloat(),
                            bottom = deviceFrame?.screenBounds?.bottom ?: snapshot.heightPx.toFloat(),
                        ) {
                        if (snapshot.image != null) {
                            drawImage(
                                image = snapshot.image,
                                dstOffset = IntOffset(screenLeft.toInt(), screenTop.toInt()),
                                dstSize = IntSize(snapshot.widthPx, snapshot.heightPx),
                            )
                        } else {
                            drawRect(
                                color = Color(0xFFF7F7F8),
                                topLeft = Offset(screenLeft, screenTop),
                                size = Size(snapshot.widthPx.toFloat(), snapshot.heightPx.toFloat()),
                            )
                            drawRoundRect(
                                color = Color(0xFF20242A),
                                topLeft = Offset(screenLeft + snapshot.widthPx * 0.39f, screenTop + 6f),
                                size = Size(snapshot.widthPx * 0.22f, 8f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f),
                            )
                            snapshot.nodes.forEach { node ->
                                if (node.id == "root") return@forEach
                                val tint = when (node.name) {
                                    "TopAppBar", "NavigationBar" -> Color(0xFFE3E8F0)
                                    "Card" -> Color(0xFFDDEBFF)
                                    "Button" -> Color(0xFFB9D4FF)
                                    else -> Color(0xFFE9EDF2)
                                }
                                drawRoundRect(
                                    color = tint,
                                    topLeft = node.bounds.topLeft + Offset(screenLeft, screenTop),
                                    size = node.bounds.size,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                        if (node.name == "Card") 18f else 8f,
                                    ),
                                )
                                if (node.name.startsWith("Text")) {
                                    val y = screenTop + node.bounds.top + node.bounds.height * 0.55f
                                    drawLine(
                                        color = Color(0xFF8A929E),
                                        start = Offset(screenLeft + node.bounds.left, y),
                                        end = Offset(screenLeft + node.bounds.left + node.bounds.width * 0.78f, y),
                                        strokeWidth = 4f,
                                    )
                                }
                            }
                        }

                        selectedNode?.let { node ->
                            drawRect(
                                color = Color(0xFF3478F6),
                                topLeft = node.bounds.topLeft + Offset(screenLeft, screenTop),
                                size = node.bounds.size,
                                style = Stroke(width = 2f / transform.scale),
                            )
                        }
                        }
                        deviceFrame?.frontImage?.let { frame ->
                            drawImage(frame, dstOffset = IntOffset.Zero, dstSize = IntSize(deviceFrame.widthPx, deviceFrame.heightPx))
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Selected component", style = MaterialTheme.typography.labelSmall)
                    Text(selectedNode?.name ?: "None", style = MaterialTheme.typography.titleMedium)
                    Text("id: ${selectedNode?.id ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    selectedNode?.properties?.entries?.take(2)?.forEach { (key, value) ->
                        Text("$key: $value", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Tap to select · Drag to pan", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 800)
@Composable
private fun LayoutlibDesignSurfaceDemoPreview() {
    MaterialTheme {
        LayoutlibDesignSurfaceDemo()
    }
}
