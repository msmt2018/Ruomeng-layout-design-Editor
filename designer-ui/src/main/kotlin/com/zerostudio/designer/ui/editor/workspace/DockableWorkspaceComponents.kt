package com.zerostudio.designer.ui.editor.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val windowChrome = Color(0xFF202329)
private val windowBody = Color(0xFF1B1D22)
private val windowStroke = Color(0xFF343842)
private val windowText = Color(0xFFE2E4E9)
private val windowMuted = Color(0xFF9AA2B1)
private val windowAccent = Color(0xFF4C8DF6)

/**
 * Desktop-style dockable tool-window shell.
 *
 * The content remains owned by the feature panel. This component owns only
 * window chrome and window-level actions, so panels can be moved between
 * docking hosts without rewriting their internal UI.
 */
@Composable
fun DockableWindowFrame(
    title: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    initiallyCollapsed: Boolean = false,
    onActivate: () -> Unit = {},
    onClose: (() -> Unit)? = null,
    onMoveToTabGroup: (() -> Unit)? = null,
    onMoveToOtherSide: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    var collapsed by remember(title) { mutableStateOf(initiallyCollapsed) }
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(windowBody)
            .border(if (active) 1.dp else .7.dp, if (active) windowAccent else windowStroke, RoundedCornerShape(3.dp))
            .semantics { contentDescription = "$title tool window" }
    ) {
        Row(
            Modifier.fillMaxWidth()
                .height(30.dp)
                .background(windowChrome)
                .semantics { role = Role.Tab; contentDescription = "$title window title bar" }
                .pointerInput(title) {
                    detectDragGestures(onDragStart = { onActivate() }) { change, _ -> change.consume() }
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.padding(start = 9.dp).weight(1f), color = if (active) Color.White else windowText,
                fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(if (collapsed) "▢" else "—", Modifier.semantics { role = Role.Button; contentDescription = if (collapsed) "Expand $title" else "Collapse $title" }
                .padding(horizontal = 7.dp).clip(RoundedCornerShape(3.dp)).background(Color.Transparent),
                color = windowMuted, fontSize = 12.sp)
            androidx.compose.foundation.clickableNoIndication { collapsed = !collapsed; onActivate() }
            Box {
                Text("⋮", Modifier.padding(horizontal = 8.dp), color = windowMuted, fontSize = 13.sp)
                androidx.compose.foundation.clickableNoIndication { menuExpanded = true; onActivate() }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Move to tab group") }, onClick = { menuExpanded = false; onMoveToTabGroup?.invoke() })
                    DropdownMenuItem(text = { Text("Move to opposite side") }, onClick = { menuExpanded = false; onMoveToOtherSide?.invoke() })
                    if (onClose != null) DropdownMenuItem(text = { Text("Hide window") }, onClick = { menuExpanded = false; onClose() })
                }
            }
            if (onClose != null) {
                Text("×", Modifier.padding(horizontal = 8.dp), color = windowMuted, fontSize = 14.sp)
                androidx.compose.foundation.clickableNoIndication { onClose() }
            }
        }
        if (!collapsed) Column(Modifier.fillMaxSize(), content = content)
    }
}

/** A draggable desktop split handle that works with mouse and touch input. */
@Composable
fun DockableResizeHandle(
    modifier: Modifier = Modifier,
    vertical: Boolean,
    onDelta: (Float) -> Unit
) {
    Box(
        modifier
            .background(Color(0xFF181A1F))
            .pointerInput(vertical) {
                detectDragGestures { change, amount ->
                    change.consume()
                    onDelta(if (vertical) amount.x else amount.y)
                }
            }
            .semantics { role = Role.Separator; contentDescription = if (vertical) "Resize vertical panes" else "Resize horizontal panes" },
        contentAlignment = Alignment.Center
    ) {
        if (vertical) {
            Box(Modifier.width(2.dp).fillMaxHeight(.22f).background(windowStroke, RoundedCornerShape(2.dp)))
        } else {
            Box(Modifier.height(2.dp).fillMaxWidth(.22f).background(windowStroke, RoundedCornerShape(2.dp)))
        }
    }
}

/**
 * Reusable two-pane split host. The ratio is stateful at the call site so the
 * owning workspace can persist it alongside the docking layout.
 */
@Composable
fun DockableSplitPane(
    first: @Composable Modifier.() -> Unit,
    second: @Composable Modifier.() -> Unit,
    modifier: Modifier = Modifier,
    vertical: Boolean = true,
    ratio: Float,
    onRatioChange: (Float) -> Unit,
    firstWeightRange: ClosedFloatingPointRange<Float> = .15f.. .85f
) {
    if (vertical) {
        Row(modifier) {
            Box(Modifier.weight(ratio.coerceIn(firstWeightRange)).fillMaxHeight()) { first(Modifier.fillMaxSize()) }
            DockableResizeHandle(Modifier.width(7.dp).fillMaxHeight(), vertical = true) { delta ->
                onRatioChange((ratio + delta / sizeWidthFallback()).coerceIn(firstWeightRange))
            }
            Box(Modifier.weight((1f - ratio).coerceAtLeast(.01f)).fillMaxHeight()) { second(Modifier.fillMaxSize()) }
        }
    } else {
        Column(modifier) {
            Box(Modifier.weight(ratio.coerceIn(firstWeightRange)).fillMaxWidth()) { first(Modifier.fillMaxSize()) }
            DockableResizeHandle(Modifier.height(7.dp).fillMaxWidth(), vertical = false) { delta ->
                onRatioChange((ratio + delta / 700f).coerceIn(firstWeightRange))
            }
            Box(Modifier.weight((1f - ratio).coerceAtLeast(.01f)).fillMaxWidth()) { second(Modifier.fillMaxSize()) }
        }
    }
}

private fun sizeWidthFallback(): Float = 900f
