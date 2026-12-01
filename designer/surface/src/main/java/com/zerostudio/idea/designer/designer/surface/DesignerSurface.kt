package com.zerostudio.idea.designer.designer.surface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.platform.graphics.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Displays only pixels returned by the real Layoutlib render pipeline.
 * Pixel-to-Bitmap conversion is moved off the Compose UI thread.
 * A missing frame is an explicit empty state, never a fabricated preview.
 */
@Composable
fun DesignerSurface(
    frame: RenderFrame?,
    modifier: Modifier = Modifier
) {
    val image by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = frame?.documentRevision,
        key2 = frame?.widthPx,
        key3 = frame?.heightPx
    ) {
        value = frame?.let { renderFrame ->
            withContext(Dispatchers.Default) { renderFrame.toImageBitmap() }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center
    ) {
        if (image == null) {
            Text(
                text = "等待真实 Layoutlib 渲染结果",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val source = image ?: return@Canvas
                val fit = minOf(size.width / source.width, size.height / source.height)
                val left = (size.width - source.width * fit) / 2f
                val top = (size.height - source.height * fit) / 2f
                translate(left, top) {
                    scale(fit, fit, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                        drawImage(source)
                    }
                }
            }
        }
    }
}
