package com.zerostudio.designer.ui.preview

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.roundToInt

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

/** Canvas preview backed by a real Layoutlib RenderSession and Android Studio device-art assets. */
@Composable
fun LayoutlibPreviewScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember(context) { LayoutlibPreviewRenderer(context) }
    val deviceArt = remember(context) { DeviceArtRenderer(context) }
    val worker = remember { LayoutlibWorker() }
    val scope = rememberCoroutineScope()

    var selectedDevice by remember { mutableStateOf(PreviewDevice.PIXEL_9_PRO_FOLD) }
    var deviceMenuExpanded by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("尚未执行 Layoutlib 渲染") }
    var loading by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewCount by remember { mutableStateOf(0) }
    val currentBitmap by rememberUpdatedState(bitmap)

    DisposableEffect(renderer, deviceArt, worker) {
        onDispose {
            worker.close {
                renderer.close()
                deviceArt.close()
                currentBitmap?.recycle()
            }
        }
    }

    val renderDevice: (PreviewDevice) -> Unit = { device ->
        if (!loading) {
            scope.launch {
                loading = true
                selectedDevice = device
                message = "正在加载 ${device.title} 设备外观并重新渲染 XML…"
                try {
                    val initialization = worker.execute { renderer.initialize() }
                    check(initialization.initialized) { initialization.message }

                    val composed = worker.execute {
                        val frame = renderer.renderFixedXml(device)
                        try {
                            deviceArt.compose(device, frame.bitmap) to frame.views.size
                        } finally {
                            frame.bitmap.recycle()
                        }
                    }

                    bitmap?.recycle()
                    bitmap = composed.first
                    viewCount = composed.second
                    message = "${device.title} · ${device.widthPx} × ${device.heightPx}px · ${device.densityDpi}dpi · Layoutlib ViewInfo ${composed.second}"
                } catch (failure: Throwable) {
                    val cause = generateSequence(failure) { it.cause }.last()
                    message = "真实设备预览失败：${cause.javaClass.simpleName}: ${cause.message ?: "无详细信息"}"
                    bitmap?.recycle()
                    bitmap = null
                    viewCount = 0
                } finally {
                    loading = false
                }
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
                Text("Layoutlib Device Canvas", color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text("XML View inflation · real device artwork", color = Color(0xFF9AA4B2), style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(
                        enabled = !loading,
                        onClick = { deviceMenuExpanded = true }
                    ) {
                        Text(selectedDevice.title)
                    }
                    DropdownMenu(
                        expanded = deviceMenuExpanded,
                        onDismissRequest = { deviceMenuExpanded = false }
                    ) {
                        PreviewDevice.entries.forEach { device ->
                            DropdownMenuItem(
                                text = { Text(device.title) },
                                onClick = {
                                    deviceMenuExpanded = false
                                    renderDevice(device)
                                }
                            )
                        }
                    }
                }
                Button(
                    enabled = !loading,
                    onClick = { renderDevice(selectedDevice) }
                ) {
                    Text("渲染")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF252932)),
            contentAlignment = Alignment.Center
        ) {
            val rendered = bitmap
            when {
                loading -> CircularProgressIndicator()
                rendered != null -> {
                    val image = rendered.asImageBitmap()
                    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                        val scale = min(size.width / image.width, size.height / image.height)
                        val width = (image.width * scale).roundToInt()
                        val height = (image.height * scale).roundToInt()
                        val left = ((size.width - width) / 2f).roundToInt()
                        val top = ((size.height - height) / 2f).roundToInt()
                        drawImage(
                            image = image,
                            dstOffset = IntOffset(left, top),
                            dstSize = IntSize(width, height)
                        )
                    }
                }
                else -> Text(
                    "选择设备并点击“渲染”，加载真实设备外观与 XML 预览",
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
        Text(
            "设备素材：assets/device-art-resources · XML：assets/layout-preview/activity_preview.xml",
            color = Color(0xFF9AA4B2),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
