package com.zerostudio.designer.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Small test surface for validating the Layoutlib runtime inside an Android APK.
 * The canvas remains empty until a real Layoutlib RenderSession returns an image.
 */
@Composable
fun LayoutlibPreviewScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val renderer = remember(context) { LayoutlibPreviewRenderer(context) }
    var message by remember { mutableStateOf("尚未初始化 Layoutlib") }
    var loading by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(renderer) {
        onDispose { renderer.close() }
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
                Text("Android in-process runtime test", color = Color(0xFF9AA4B2), style = MaterialTheme.typography.bodySmall)
            }
            Button(
                enabled = !loading,
                onClick = {
                    scope.launch {
                        loading = true
                        val result = withContext(Dispatchers.IO) { renderer.initialize() }
                        ready = result.initialized
                        message = result.message
                        loading = false
                    }
                }
            ) {
                Text(if (ready) "重新初始化" else "初始化 Layoutlib")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF252932), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (ready) "Bridge 已就绪" else "等待真实 XML 渲染结果",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "此画布不会绘制模拟控件或伪造预览图像。",
                        color = Color(0xFFB4BCC8),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        Text(
            message,
            modifier = Modifier.fillMaxWidth(),
            color = if (ready) Color(0xFF8BD5A5) else Color(0xFFFFC078),
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "固定测试布局：assets/layout-preview/activity_preview.xml",
            color = Color(0xFF9AA4B2),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
