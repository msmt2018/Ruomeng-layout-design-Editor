package com.zerostudio.designer.ui.editor.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.semantics.contentDescription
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

/** Desktop-style tool-window chrome; panel content stays independently composable. */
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
        modifier.clip(RoundedCornerShape(3.dp))
            .background(windowBody)
            .border(if (active) 1.dp else .7.dp, if (active) windowAccent else windowStroke, RoundedCornerShape(3.dp))
            .semantics { contentDescription = "$title tool window" }
    ) {
        Row(
            Modifier.fillMaxWidth().height(30.dp).background(windowChrome)
                .clickable { onActivate() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.padding(start = 9.dp).weight(1f), color = if (active) Color.White else windowText,
                fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text(if (collapsed) "▢" else "—",
                Modifier.clickable { collapsed = !collapsed; onActivate() }
                    .semantics { contentDescription = if (collapsed) "Expand $title" else "Collapse $title" }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                color = windowMuted, fontSize = 12.sp)
            Box {
                Text("⋮", Modifier.clickable { menuExpanded = true; onActivate() }.padding(horizontal = 8.dp, vertical = 5.dp),
                    color = windowMuted, fontSize = 13.sp)
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    if (onMoveToTabGroup != null) {
                        DropdownMenuItem(text = { Text("Move to tab group") }, onClick = { menuExpanded = false; onMoveToTabGroup() })
                    }
                    if (onMoveToOtherSide != null) {
                        DropdownMenuItem(text = { Text("Move to opposite side") }, onClick = { menuExpanded = false; onMoveToOtherSide() })
                    }
                    if (onClose != null) DropdownMenuItem(text = { Text("Hide window") }, onClick = { menuExpanded = false; onClose() })
                }
            }
            if (onClose != null) Text("×", Modifier.clickable { onClose() }.padding(horizontal = 9.dp, vertical = 4.dp),
                color = windowMuted, fontSize = 14.sp)
        }
        if (!collapsed) Column(Modifier.fillMaxSize(), content = content)
    }
}

/** Draggable separator shared by horizontal and vertical docking splits. */
@Composable
fun DockableResizeHandle(
    modifier: Modifier = Modifier,
    vertical: Boolean,
    onDelta: (Float) -> Unit
) {
    Box(
        modifier.background(Color(0xFF181A1F))
            .pointerInput(vertical) {
                detectDragGestures { change, amount ->
                    change.consume()
                    onDelta(if (vertical) amount.x else amount.y)
                }
            }
            .semantics { contentDescription = if (vertical) "Resize side-by-side windows" else "Resize stacked windows" },
        contentAlignment = Alignment.Center
    ) {
        if (vertical) Box(Modifier.width(2.dp).fillMaxHeight(.22f).background(windowStroke, RoundedCornerShape(2.dp)))
        else Box(Modifier.height(2.dp).fillMaxWidth(.22f).background(windowStroke, RoundedCornerShape(2.dp)))
    }
}

/** Reusable two-window split. Ratio is owned by the caller for persistence. */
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
    BoxWithConstraints(modifier) {
        val boundedRatio = ratio.coerceIn(firstWeightRange)
        if (vertical) {
            val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(boundedRatio).fillMaxHeight()) { first(Modifier.fillMaxSize()) }
                DockableResizeHandle(Modifier.width(7.dp).fillMaxHeight(), vertical = true) { delta ->
                    onRatioChange((boundedRatio + delta / widthPx).coerceIn(firstWeightRange))
                }
                Box(Modifier.weight(1f - boundedRatio).fillMaxHeight()) { second(Modifier.fillMaxSize()) }
            }
        } else {
            val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(boundedRatio).fillMaxWidth()) { first(Modifier.fillMaxSize()) }
                DockableResizeHandle(Modifier.height(7.dp).fillMaxWidth(), vertical = false) { delta ->
                    onRatioChange((boundedRatio + delta / heightPx).coerceIn(firstWeightRange))
                }
                Box(Modifier.weight(1f - boundedRatio).fillMaxWidth()) { second(Modifier.fillMaxSize()) }
            }
        }
    }
}


/** Tabbed tool-window group for desktop IDE-style stacked tool windows. */
@Composable
fun DockableWindowTabGroup(
    title: String,
    tabs: List<String>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(Int) -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(3.dp))
            .background(windowBody)
            .border(1.dp, windowStroke, RoundedCornerShape(3.dp))
            .semantics { contentDescription = "$title tool window group" }
    ) {
        Row(
            Modifier.fillMaxWidth().height(30.dp).background(windowChrome),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.padding(start = 9.dp).weight(1f),
                color = windowText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(
            Modifier.fillMaxWidth().height(32.dp).background(Color(0xFF191B20)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable { onSelectTab(index) }
                        .background(if (selectedIndex == index) windowBody else Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(tab, color = if (selectedIndex == index) Color.White else windowMuted,
                        fontSize = 10.sp, fontWeight = if (selectedIndex == index) FontWeight.SemiBold else FontWeight.Normal)
                    if (selectedIndex == index) {
                        Box(Modifier.padding(top = 4.dp).width(28.dp).height(2.dp)
                            .background(windowAccent, RoundedCornerShape(2.dp)))
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) { content(selectedIndex) }
        }
    }
}
