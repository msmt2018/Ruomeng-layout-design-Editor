package com.zerostudio.designer.ui.editor.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DesignerComponentWindow(
    title: String,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    minimized: Boolean,
    focused: Boolean,
    onFocus: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit = {},
    onResize: (Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val foreground = Color(0xFFE2E6ED)
    val muted = Color(0xFF9AA2B1)
    val header = Color(0xFF252932)
    Box(
        Modifier.pointerInput(title) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                onFocus()
            }
        }.offset(x.dp, y.dp).zIndex(if (focused) 10f else 0f)
            .width(width.dp)
            .height(if (minimized) 36.dp else height.dp)
            .shadow(16.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1B1D22))
            .border(1.dp, Color(0xFF46546A), RoundedCornerShape(6.dp))
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(36.dp).background(header)
                    .pointerInput(title) {
                        detectDragGestures(onDragStart = { onFocus() }, onDragEnd = onDragEnd) { change, drag ->
                            change.consume()
                            onDrag(drag.x, drag.y)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.padding(start = 10.dp).size(7.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF82B1FF)))
                Text(title, Modifier.weight(1f).padding(start = 9.dp), color = foreground, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text(if (minimized) "□" else "—",
                    Modifier.padding(horizontal = 9.dp).clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF343A45)).clickable(onClick = onMinimize)
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    color = muted, fontSize = 11.sp)
                Text("×", Modifier.padding(horizontal = 10.dp).clickable(onClick = onClose),
                    color = muted, fontSize = 15.sp)
            }
            if (!minimized) {
                Box(Modifier.weight(1f).fillMaxWidth()) { content() }
                Row(Modifier.fillMaxWidth().height(18.dp).background(Color(0xFF202329)), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("${width.toInt()} × ${height.toInt()} dp", color = muted, fontSize = 7.sp, modifier = Modifier.padding(end = 6.dp))
                    Box(Modifier.size(22.dp).pointerInput(Unit) {
                        detectDragGestures(onDragStart = { onFocus() }) { change, drag ->
                            change.consume()
                            onResize(drag.x, drag.y)
                        }
                    }, contentAlignment = Alignment.Center) {
                        Text("◢", color = Color(0xFF82B1FF), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
