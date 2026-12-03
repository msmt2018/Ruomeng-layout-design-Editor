package com.zerostudio.designer.ui.preview

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

private class LayoutlibWorker {
    private val thread = HandlerThread("LayoutlibPreviewRender").apply { start() }
    private val handler = Handler(thread.looper)

    suspend fun <T> execute(block: () -> T): T =
        suspendCancellableCoroutine { continuation ->
            val accepted = handler.post {
                try {
                    if (continuation.isActive) continuation.resume(block())
                } catch (failure: Throwable) {
                    if (continuation.isActive) continuation.resumeWithException(failure)
                }
            }
            if (!accepted) continuation.resumeWithException(
                IllegalStateException("Layoutlib render thread is not available")
            )
        }

    fun close(after: () -> Unit) {
        handler.post {
            runCatching(after)
            thread.quitSafely()
        }
    }
}

/** Canvas-only test surface. The displayed bitmap must come from Layoutlib RenderSession. */
@Composable
fun LayoutlibPreviewScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember(context) { LayoutlibPreviewRenderer(context) }
    val worker = remember { LayoutlibWorker() }
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("尚未执行 Layoutlib 渲染") }
    var loading by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewCount by remember { mutableStateOf(0) }
    val currentBitmap by rememberUpdatedState(bitmap)

    DisposableEffect(renderer, worker) {
        onDispose {
            worker.close {
                renderer.close()
                currentBitmap?.recycle()
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().background(Color(0xFF17191E)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Layoutlib XML Preview", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text("Fixed XML · real Bridge / RenderSession", color = Color(0xFF9AA4B2), style = MaterialTheme.typography.bodySmall)
            }
            Button(
                enabled = !loading,
                onClick = {
                    scope.launch {
                        loading = true
                        message = "正在初始化 Layoutlib 并渲染固定 XML…"
                        try {
                            val initialization = worker.execute { renderer.initialize() }
                            if (!initialization.initialized) {
                                message = initialization.message
                                bitmap?.recycle()
                                bitmap = null
                                viewCount = 0
                            } else {
                                val frame = worker.execute { renderer.renderFixedXml() }
                                bitmap?.recycle()
                                bitmap = frame.bitmap
                                viewCount = frame.views.size
                                message = "Layoutlib 渲染成功：${frame.bitmap.width} × ${frame.bitmap.height}px"
                            }
                        } catch (failure: Throwable) {
                            val cause = generateSequence(failure) { it.cause }.last()
                            message = "真实 Layoutlib 渲染失败：${cause.javaClass.simpleName}: ${cause.message ?: "无详细信息"}"
                            bitmap?.recycle()
                            bitmap = null
                            viewCount = 0
                        } finally {
                            loading = false
                        }
                    }
                }
            ) {
                Text("渲染 XML")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF252932), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            val rendered = bitmap
            when {
                loading -> CircularProgressIndicator()
                rendered != null -> Image(
                    bitmap = rendered.asImageBitmap(),
                    contentDescription = "Layoutlib rendered XML layout",
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    contentScale = ContentScale.Fit
                )
                else -> Text(
                    "等待 Layoutlib 返回真实渲染图像",
                    color = Color(0xFFB4BCC8),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Text(
            message,
            modifier = Modifier.fillMaxWidth(),
            color = if (bitmap != null) Color(0xFF8BD5A5) else Color(0xFFFFC078),
            style = MaterialTheme.typography.bodySmall
        )
        if (bitmap != null) {
            Text(
                "ViewInfo 节点：$viewCount",
                color = Color(0xFF9AA4B2),
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(
            "assets/layout-preview/activity_preview.xml",
            color = Color(0xFF9AA4B2),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
