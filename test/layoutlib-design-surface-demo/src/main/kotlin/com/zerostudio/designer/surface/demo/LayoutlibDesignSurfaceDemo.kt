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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlin.math.min

private const val SCENE_WIDTH = 360f
private const val SCENE_HEIGHT = 680f

/**
 * Standalone demonstration of a Compose design surface.
 *
 * The supplied scene is synthetic geometry; this composable is ready to receive
 * renderer-provided snapshots through a future state/provider adapter.
 */
@Composable
fun LayoutlibDesignSurfaceDemo(modifier: Modifier = Modifier) {
    val scene = remember { createDemoScene() }
    var selectedId by remember { mutableStateOf("hero") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val selectedNode = scene.nodeById(selectedId)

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
                Text("Synthetic scene · Layoutlib adapter pending", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { zoom = (zoom - 0.1f).coerceAtLeast(0.5f) }) { Text("−") }
                Text("${(zoom * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = { zoom = (zoom + 0.1f).coerceAtMost(2f) }) { Text("+") }
                TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Reset") }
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
                    .pointerInput(scene, zoom, pan) {
                        detectTapGestures { tap ->
                            val baseScale = min(size.width / SCENE_WIDTH, size.height / SCENE_HEIGHT) * zoom
                            val origin = Offset(
                                (size.width - SCENE_WIDTH * baseScale) / 2f + pan.x,
                                (size.height - SCENE_HEIGHT * baseScale) / 2f + pan.y,
                            )
                            val scenePoint = Offset((tap.x - origin.x) / baseScale, (tap.y - origin.y) / baseScale)
                            scene.hitTest(scenePoint)?.let { selectedId = it.id }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            pan += dragAmount
                        }
                    },
            ) {
                val fitScale = min(size.width / SCENE_WIDTH, size.height / SCENE_HEIGHT) * zoom
                val originX = (size.width - SCENE_WIDTH * fitScale) / 2f + pan.x
                val originY = (size.height - SCENE_HEIGHT * fitScale) / 2f + pan.y

                translate(left = originX, top = originY) {
                    scale(scaleX = fitScale, scaleY = fitScale, pivot = Offset.Zero) {
                        // Device preview bezel and screen area.
                        drawRoundRect(color = Color(0xFF090A0C), topLeft = Offset(8f, 8f), size = androidx.compose.ui.geometry.Size(344f, 664f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(32f))
                        drawRoundRect(color = Color(0xFFF7F7F8), topLeft = Offset(24f, 24f), size = androidx.compose.ui.geometry.Size(312f, 632f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f))
                        drawRoundRect(color = Color(0xFF20242A), topLeft = Offset(140f, 30f), size = androidx.compose.ui.geometry.Size(80f, 8f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))

                        scene.nodes.filter { it.id != "root" }.forEachIndexed { index, node ->
                            val tint = when (node.id) {
                                "header", "footer" -> Color(0xFFE3E8F0)
                                "hero" -> Color(0xFFDDEBFF)
                                "action" -> Color(0xFFB9D4FF)
                                else -> Color(0xFFE9EDF2)
                            }
                            drawRoundRect(
                                color = tint,
                                topLeft = node.bounds.topLeft,
                                size = node.bounds.size,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(if (node.id == "hero") 18f else 8f),
                            )
                            if (node.id == selectedId) {
                                drawRoundRect(
                                    color = Color(0xFF3478F6),
                                    topLeft = node.bounds.topLeft,
                                    size = node.bounds.size,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f),
                                    style = Stroke(width = 3f),
                                )
                            }
                            // Small visual details emulate text blocks without claiming real rendering.
                            if (node.id == "title" || node.id == "hero-title" || node.id == "hero-body") {
                                val lineY = node.bounds.top + node.bounds.height * 0.55f
                                drawLine(Color(0xFF8A929E), Offset(node.bounds.left, lineY), Offset(node.bounds.right * 0.78f, lineY), strokeWidth = 4f)
                            }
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
                    Text(selectedNode?.label ?: "None", style = MaterialTheme.typography.titleMedium)
                    Text("id: ${selectedNode?.id ?: "—"}", style = MaterialTheme.typography.bodySmall)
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
