package com.zerostudio.designer.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zerostudio.designer.ui.editor.model.LayoutNode

private data class ValidationIssue(
    val nodeId: String,
    val title: String,
    val detail: String,
    val isError: Boolean
)

private fun validateDemoLayout(root: LayoutNode): List<ValidationIssue> {
    val issues = mutableListOf<ValidationIssue>()
    fun visit(node: LayoutNode) {
        if (node.id.isBlank()) issues += ValidationIssue(node.id, "Missing component ID", node.type, true)
        if ("android:layout_width" !in node.attributes) {
            issues += ValidationIssue(node.id, "Missing layout_width", node.type, true)
        }
        if ("android:layout_height" !in node.attributes) {
            issues += ValidationIssue(node.id, "Missing layout_height", node.type, true)
        }
        node.attributes.forEach { (key, value) ->
            if (value.contains("TODO", ignoreCase = true)) {
                issues += ValidationIssue(node.id, "Unresolved value", "$key = $value", false)
            }
        }
        node.children.forEach(::visit)
    }
    visit(root)
    return issues
}

private fun LayoutNode.countNodes(): Int = 1 + children.sumOf { it.countNodes() }

@Composable
internal fun LayoutValidationDialog(
    root: LayoutNode,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val issues = remember(root) { validateDemoLayout(root) }
    val foreground = Color(0xFFE2E4E9)
    val muted = Color(0xFF9AA2B1)
    val surface = Color(0xFF282B33)
    val divider = Color(0xFF343842)
    val error = Color(0xFFF25C54)
    val warning = Color(0xFFF2B84B)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = surface,
        title = { Text("Layout Validation · Demo", color = foreground, fontSize = 14.sp) },
        text = {
            Column(Modifier.heightIn(max = 380.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Errors: ${issues.count { it.isError }}", color = error, fontSize = 9.sp)
                    Text("Warnings: ${issues.count { !it.isError }}", color = warning, fontSize = 9.sp)
                    Text("Nodes: ${root.countNodes()}", color = muted, fontSize = 9.sp)
                }
                HorizontalDivider(Modifier.padding(vertical = 7.dp), color = divider)
                if (issues.isEmpty()) {
                    Text("No issues detected in the demo document.", color = Color(0xFF72C995), fontSize = 10.sp)
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        issues.forEach { issue ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onSelect(issue.nodeId) }.padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (issue.isError) "●" else "▲", color = if (issue.isError) error else warning, fontSize = 9.sp)
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    Text(issue.title, color = foreground, fontSize = 9.sp)
                                    Text("${issue.detail} · @+id/${issue.nodeId}", color = muted, fontSize = 8.sp)
                                }
                                Text("Go", color = Color(0xFF4C8DF6), fontSize = 8.sp)
                            }
                        }
                    }
                }
                Text(
                    "Demo validator only · Android resource and XML diagnostics are not connected.",
                    color = muted,
                    fontSize = 8.sp
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
